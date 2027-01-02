package com.islamsenegal

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.annotation.ExperimentalCoilApi
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals

class ArtworkDecodingTest {
    // Compose decides the Skiko version. Coil built against another one still compiles and links,
    // then fails when it decodes an image.
    @OptIn(ExperimentalCoilApi::class)
    @Test
    fun coilDecodesAnImageWithTheSkikoVersionOfCompose() =
        runTest {
            val png = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg=="
            val context = PlatformContext.INSTANCE
            // The test blocks the main thread, where Coil otherwise starts its requests.
            val loader = ImageLoader.Builder(context).mainCoroutineContext(Dispatchers.Default).build()

            val result = loader.execute(ImageRequest.Builder(context).data(Base64.decode(png)).build())

            if (result is ErrorResult) throw result.throwable
            assertEquals(1, result.image?.width)
        }
}
