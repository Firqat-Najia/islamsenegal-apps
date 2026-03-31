#!/usr/bin/env python3
"""
Update Google Play Store listing for Islam Senegal
Usage: python3 scripts/update-playstore-listing.py
Run from project root: /Users/omardoucoure/Documents/OmApps/IslamSenegalKMP/
"""

import json
import time
import jwt
import requests
import os

# Configuration
PACKAGE_NAME = "com.islam.senegal"
CREDENTIALS_PATH = "credentials/play-store-service-account.json"

# Store listing content
LISTINGS = {
    "fr-FR": {
        "title": "Islam Sénégal",
        "shortDescription": "Conférences islamiques, Coran, Fatwas et actualités islamiques du Sénégal",
        "fullDescription": """Islam Sénégal est votre application de référence pour le contenu islamique au Sénégal et en Afrique francophone.

🎙️ CONFÉRENCES ISLAMIQUES
- Des centaines de conférences de scholars sénégalais et africains
- Contenu en wolof, français et arabe
- Téléchargement pour écoute hors ligne
- Lecture en arrière-plan continue

📖 CORAN
- Récitations complètes du Coran
- Par les meilleurs récitateurs
- Navigation par sourate

⚖️ FATWAS ET QUESTIONS RELIGIEUSES
- Réponses aux questions islamiques
- Classées par catégorie
- Fatwas de scholars reconnus

📰 ACTUALITÉS ISLAMIQUES
- Articles et nouvelles de la communauté musulmane sénégalaise
- Événements religieux

⭐ FONCTIONNALITÉS
- Favoris pour sauvegarder vos contenus préférés
- Téléchargement pour écoute hors ligne
- Lecture en arrière-plan
- Interface simple et épurée
- Disponible en français

Que vous soyez étudiant en sciences islamiques ou simplement désireux d'approfondir votre foi, Islam Sénégal vous accompagne dans votre cheminement spirituel."""
    },
    "en-US": {
        "title": "Islam Senegal",
        "shortDescription": "Islamic lectures, Quran, Fatwas and Islamic news from Senegal",
        "fullDescription": """Islam Senegal is your go-to app for Islamic content from Senegal and French-speaking Africa.

🎙️ ISLAMIC LECTURES
- Hundreds of lectures from Senegalese and African scholars
- Content in Wolof, French and Arabic
- Download for offline listening
- Continuous background playback

📖 QURAN
- Complete Quran recitations
- By the best reciters
- Navigate by surah

⚖️ FATWAS & RELIGIOUS QUESTIONS
- Answers to Islamic questions
- Organized by category
- Fatwas from recognized scholars

📰 ISLAMIC NEWS
- Articles and news from the Senegalese Muslim community
- Religious events

⭐ FEATURES
- Favorites to save your preferred content
- Download for offline listening
- Background playback
- Simple and clean interface
- Available in French

Whether you are a student of Islamic sciences or simply looking to deepen your faith, Islam Senegal accompanies you on your spiritual journey."""
    }
}


def main():
    script_dir = os.path.dirname(os.path.abspath(__file__))
    project_dir = os.path.dirname(script_dir)
    creds_path = os.path.join(project_dir, CREDENTIALS_PATH)

    # Fallback to shared credentials
    if not os.path.exists(creds_path):
        creds_path = os.path.join(
            os.path.dirname(project_dir),
            "credentials/play-store-service-account.json"
        )

    print(f"Loading credentials from: {creds_path}")

    if not os.path.exists(creds_path):
        print(f"ERROR: Credentials not found at {creds_path}")
        print("Place your service account JSON at: credentials/play-store-service-account.json")
        return 1

    with open(creds_path) as f:
        creds = json.load(f)

    print(f"Service account: {creds['client_email']}")

    # Generate JWT token
    now = int(time.time())
    payload = {
        'iss': creds['client_email'],
        'scope': 'https://www.googleapis.com/auth/androidpublisher',
        'aud': 'https://oauth2.googleapis.com/token',
        'iat': now,
        'exp': now + 3600
    }

    print("Generating JWT token...")
    token = jwt.encode(payload, creds['private_key'], algorithm='RS256')

    # Exchange for access token
    print("Exchanging for access token...")
    response = requests.post('https://oauth2.googleapis.com/token', data={
        'grant_type': 'urn:ietf:params:oauth:grant-type:jwt-bearer',
        'assertion': token
    })

    if not response.ok:
        print(f"Error getting access token: {response.text}")
        return 1

    access_token = response.json()['access_token']
    print("Got access token")

    # Create edit
    print("Creating edit...")
    edit_response = requests.post(
        f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits',
        headers={'Authorization': f'Bearer {access_token}'},
        json={}
    )

    if not edit_response.ok:
        print(f"Error creating edit: {edit_response.text}")
        return 1

    edit_id = edit_response.json()['id']
    print(f"Edit created: {edit_id}")

    # Update listings for each language
    for language, content in LISTINGS.items():
        print(f"Updating listing for {language}...")

        listing_response = requests.put(
            f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits/{edit_id}/listings/{language}',
            headers={'Authorization': f'Bearer {access_token}'},
            json={
                'language': language,
                'title': content['title'],
                'shortDescription': content['shortDescription'],
                'fullDescription': content['fullDescription']
            }
        )

        if not listing_response.ok:
            print(f"Error updating {language} listing: {listing_response.text}")
        else:
            print(f"  ✓ {language} listing updated")

    # Commit edit
    print("Committing edit...")
    commit_response = requests.post(
        f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE_NAME}/edits/{edit_id}:commit',
        headers={'Authorization': f'Bearer {access_token}'}
    )

    if not commit_response.ok:
        print(f"Error committing edit: {commit_response.text}")
        return 1

    print("=" * 50)
    print("SUCCESS! Play Store listing updated")
    print(f"Package: {PACKAGE_NAME}")
    print("Languages: French (fr-FR), English (en-US)")
    print("=" * 50)

    return 0


if __name__ == '__main__':
    exit(main())
