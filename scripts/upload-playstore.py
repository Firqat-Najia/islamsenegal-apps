#!/usr/bin/env python3
"""
Upload AAB to Google Play Store for Islam Senegal
Usage: python3 scripts/upload-playstore.py [track] [rollout]
  track: internal | alpha | beta | production  (default: internal)
  rollout: 0.05-1.0 for staged rollout (default: 1.0)
Run from project root: /Users/omardoucoure/Documents/OmApps/IslamSenegalKMP/
"""

import json
import time
import jwt
import requests
import os
import sys
import glob

# Configuration
PACKAGE_NAME = "com.islam.senegal"
CREDENTIALS_PATH = "credentials/play-store-service-account.json"
AAB_PATH = "composeApp/build/outputs/bundle/release/composeApp-release.aab"

RELEASE_NOTES = {
    "fr-FR": "Corrections de bugs et améliorations de la stabilité.",
    "en-US": "Bug fixes and stability improvements."
}


def get_access_token(creds_path):
    with open(creds_path) as f:
        creds = json.load(f)

    print(f"Service account: {creds['client_email']}")

    now = int(time.time())
    payload = {
        'iss': creds['client_email'],
        'scope': 'https://www.googleapis.com/auth/androidpublisher',
        'aud': 'https://oauth2.googleapis.com/token',
        'iat': now,
        'exp': now + 3600
    }

    token = jwt.encode(payload, creds['private_key'], algorithm='RS256')

    response = requests.post('https://oauth2.googleapis.com/token', data={
        'grant_type': 'urn:ietf:params:oauth:grant-type:jwt-bearer',
        'assertion': token
    })

    if not response.ok:
        raise Exception(f"Error getting access token: {response.text}")

    return response.json()['access_token']


def main():
    track = sys.argv[1] if len(sys.argv) > 1 else 'internal'
    rollout = float(sys.argv[2]) if len(sys.argv) > 2 else 1.0

    script_dir = os.path.dirname(os.path.abspath(__file__))
    project_dir = os.path.dirname(script_dir)
    creds_path = os.path.join(project_dir, CREDENTIALS_PATH)

    # Fallback to shared credentials
    if not os.path.exists(creds_path):
        creds_path = os.path.join(
            os.path.dirname(project_dir),
            "credentials/play-store-service-account.json"
        )

    aab_path = os.path.join(project_dir, AAB_PATH)

    if not os.path.exists(creds_path):
        print(f"ERROR: Credentials not found at {creds_path}")
        return 1

    if not os.path.exists(aab_path):
        print(f"ERROR: AAB not found at {aab_path}")
        print("Build first: ./gradlew :composeApp:bundleRelease")
        return 1

    print(f"Uploading to track: {track}" + (f" ({rollout*100:.0f}% rollout)" if rollout < 1.0 else ""))
    print(f"AAB: {aab_path}")

    access_token = get_access_token(creds_path)
    headers = {'Authorization': f'Bearer {access_token}'}

    # Create edit
    edit_resp = requests.post(
        f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits',
        headers=headers, json={}
    )
    if not edit_resp.ok:
        print(f"Error creating edit: {edit_resp.text}")
        return 1
    edit_id = edit_resp.json()['id']
    print(f"Edit created: {edit_id}")

    # Upload AAB
    print("Uploading AAB...")
    with open(aab_path, 'rb') as f:
        upload_resp = requests.post(
            f'https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE_NAME}/edits/{edit_id}/bundles',
            headers={**headers, 'Content-Type': 'application/octet-stream'},
            data=f
        )

    if not upload_resp.ok:
        print(f"Error uploading AAB: {upload_resp.text}")
        return 1

    version_code = upload_resp.json()['versionCode']
    print(f"  ✓ AAB uploaded, versionCode: {version_code}")

    # Assign to track
    release = {
        'versionCodes': [str(version_code)],
        'releaseNotes': [
            {'language': lang, 'text': text}
            for lang, text in RELEASE_NOTES.items()
        ],
        'status': 'completed' if rollout == 1.0 else 'inProgress',
    }
    if rollout < 1.0:
        release['userFraction'] = rollout

    track_resp = requests.put(
        f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits/{edit_id}/tracks/{track}',
        headers=headers,
        json={'releases': [release]}
    )

    if not track_resp.ok:
        print(f"Error assigning to track: {track_resp.text}")
        return 1
    print(f"  ✓ Assigned to {track} track")

    # Commit
    commit_resp = requests.post(
        f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits/{edit_id}:commit',
        headers=headers
    )

    if not commit_resp.ok:
        print(f"Error committing: {commit_resp.text}")
        return 1

    print("=" * 50)
    print("SUCCESS! AAB uploaded to Play Store")
    print(f"Package: {PACKAGE_NAME}")
    print(f"Track: {track}")
    print(f"Version: {version_code}")
    print("=" * 50)

    return 0


if __name__ == '__main__':
    exit(main())
