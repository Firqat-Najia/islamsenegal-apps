#import <Foundation/Foundation.h>
#import <MediaPlayer/MediaPlayer.h>
#import <dispatch/dispatch.h>
#import <jni.h>

// Keep MediaPlayer objects and the callback reference on the AppKit main queue.
static JavaVM *javaVM;
static jobject receiver;
static jmethodID remoteCommand;
static NSArray<MPRemoteCommand *> *commands;
static NSMutableArray *targets;

static void withJNI(void (^operation)(JNIEnv *)) {
    JNIEnv *env;
    jint status = (*javaVM)->GetEnv(javaVM, (void **)&env, JNI_VERSION_1_8);
    BOOL attached = status == JNI_EDETACHED;
    if (status != JNI_OK && !attached) {
        return;
    }
    if (attached && (*javaVM)->AttachCurrentThreadAsDaemon(javaVM, (void **)&env, NULL) != JNI_OK) {
        return;
    }
    operation(env);
    if (attached) {
        (*javaVM)->DetachCurrentThread(javaVM);
    }
}

static NSString *copyString(JNIEnv *env, jstring value) {
    const jchar *characters = (*env)->GetStringChars(env, value, NULL);
    if (characters == NULL) {
        return @"";
    }
    NSString *string = [[NSString alloc] initWithCharacters:characters length:(NSUInteger)(*env)->GetStringLength(env, value)];
    (*env)->ReleaseStringChars(env, value, characters);
    return string;
}

JNIEXPORT void JNICALL Java_com_islamsenegal_desktop_player_MacNowPlaying_register(JNIEnv *env, jobject instance) {
    (*env)->GetJavaVM(env, &javaVM);
    jobject reference = (*env)->NewGlobalRef(env, instance);
    jmethodID callback = (*env)->GetMethodID(env, (*env)->GetObjectClass(env, instance), "onRemoteCommand", "(ID)V");
    if (callback == NULL) {
        (*env)->DeleteGlobalRef(env, reference);
        return;
    }
    dispatch_async(dispatch_get_main_queue(), ^{
        receiver = reference;
        remoteCommand = callback;
        MPRemoteCommandCenter *center = MPRemoteCommandCenter.sharedCommandCenter;
        commands = @[
            center.playCommand, center.pauseCommand, center.togglePlayPauseCommand,
            center.previousTrackCommand, center.nextTrackCommand, center.changePlaybackPositionCommand
        ];
        targets = [NSMutableArray arrayWithCapacity:commands.count];
        [commands enumerateObjectsUsingBlock:^(MPRemoteCommand *command, NSUInteger index, BOOL *stop) {
            id target = [command addTargetWithHandler:^MPRemoteCommandHandlerStatus(MPRemoteCommandEvent *event) {
                double position = [event isKindOfClass:MPChangePlaybackPositionCommandEvent.class]
                    ? ((MPChangePlaybackPositionCommandEvent *) event).positionTime : 0;
                dispatch_async(dispatch_get_main_queue(), ^{
                    if (receiver != NULL) {
                        withJNI(^(JNIEnv *callbackEnv) {
                            (*callbackEnv)->CallVoidMethod(callbackEnv, receiver, remoteCommand, (jint) index, position);
                            if ((*callbackEnv)->ExceptionCheck(callbackEnv)) {
                                (*callbackEnv)->ExceptionDescribe(callbackEnv);
                                (*callbackEnv)->ExceptionClear(callbackEnv);
                            }
                        });
                    }
                });
                return MPRemoteCommandHandlerStatusSuccess;
            }];
            [targets addObject:target];
        }];
    });
}

JNIEXPORT void JNICALL Java_com_islamsenegal_desktop_player_MacNowPlaying_publish(
    JNIEnv *env, jobject instance, jstring title, jstring artist, jdouble position, jdouble duration,
    jdouble rate, jboolean previous, jboolean next
) {
    NSString *trackTitle = copyString(env, title);
    NSString *trackArtist = copyString(env, artist);
    dispatch_async(dispatch_get_main_queue(), ^{
        MPRemoteCommandCenter *center = MPRemoteCommandCenter.sharedCommandCenter;
        center.playCommand.enabled = rate == 0;
        center.pauseCommand.enabled = rate != 0;
        center.togglePlayPauseCommand.enabled = YES;
        center.previousTrackCommand.enabled = previous;
        center.nextTrackCommand.enabled = next;
        center.changePlaybackPositionCommand.enabled = duration > 0;

        NSMutableDictionary *info = [@{
            MPMediaItemPropertyTitle: trackTitle,
            MPMediaItemPropertyArtist: trackArtist,
            MPNowPlayingInfoPropertyElapsedPlaybackTime: @(position),
            MPNowPlayingInfoPropertyPlaybackRate: @(rate),
            MPNowPlayingInfoPropertyMediaType: @(MPNowPlayingInfoMediaTypeAudio)
        } mutableCopy];
        if (duration > 0) {
            info[MPMediaItemPropertyPlaybackDuration] = @(duration);
        }
        MPNowPlayingInfoCenter *nowPlaying = MPNowPlayingInfoCenter.defaultCenter;
        nowPlaying.nowPlayingInfo = info;
        nowPlaying.playbackState = rate == 0 ? MPNowPlayingPlaybackStatePaused : MPNowPlayingPlaybackStatePlaying;
    });
}

JNIEXPORT void JNICALL Java_com_islamsenegal_desktop_player_MacNowPlaying_unregister(JNIEnv *env, jobject instance) {
    dispatch_async(dispatch_get_main_queue(), ^{
        MPNowPlayingInfoCenter *nowPlaying = MPNowPlayingInfoCenter.defaultCenter;
        nowPlaying.playbackState = MPNowPlayingPlaybackStateStopped;
        nowPlaying.nowPlayingInfo = nil;
        [commands enumerateObjectsUsingBlock:^(MPRemoteCommand *command, NSUInteger index, BOOL *stop) {
            [command removeTarget:targets[index]];
        }];
        commands = nil;
        targets = nil;
        if (receiver != NULL) {
            withJNI(^(JNIEnv *callbackEnv) { (*callbackEnv)->DeleteGlobalRef(callbackEnv, receiver); });
            receiver = NULL;
        }
    });
}
