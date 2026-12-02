# Dossier théorique — Sécurisation de la plateforme de covoiturage avec Spring Security

> Document réalisé dans le cadre du brief "Sécurisation de la plateforme de covoiturage : Spring Security et Basic Auth" — YouCode / Simplon Maghreb.

## Sommaire

- [A - Sécurité Web et concepts de base](#a---sécurité-web-et-concepts-de-base)
- [B - Architecture moderne de Spring Security (Spring 6+)](#b---architecture-moderne-de-spring-security-spring-6)
- [C - Configuration moderne et gestion des utilisateurs](#c---configuration-moderne-et-gestion-des-utilisateurs)
- [D - Basic Auth : fonctionnement et sécurisation d'une API](#d---basic-auth--fonctionnement-et-sécurisation-dune-api)
- [E - CSRF, CORS, sessions et Form Login](#e---csrf-cors-sessions-et-form-login)

---

## A - Sécurité Web et concepts de base

### A.1 Authentification vs Autorisation

**Authentification** = répondre à la question *"Qui es-tu ?"*. C'est l'étape où le système vérifie l'identité de la personne qui fait la requête.

> Exemple sur la plateforme : quand Hamid (un conducteur) envoie une requête avec son email et son mot de passe, le système vérifie que c'est bien lui. C'est l'authentification.

**Autorisation** = répondre à la question *"As-tu le droit de faire ça ?"*, une fois que l'identité est confirmée.

> Exemple : une fois authentifié, Hamid a le rôle `CONDUCTEUR`. Il a le droit de publier un trajet (`POST /api/trajets`), mais pas le droit de réserver une place (`POST /api/reservations`), réservé au rôle `PASSAGER`. C'est l'autorisation.

**Résumé** : l'authentification vient toujours **avant** l'autorisation. On ne peut pas vérifier les droits de quelqu'un dont on ne connaît pas encore l'identité.

### A.2 Attaques Web courantes

#### Brute force
L'attaquant essaie **toutes les combinaisons possibles** de mot de passe jusqu'à trouver la bonne, souvent de façon automatisée (des milliers de tentatives par seconde).

> Sur la plateforme : si rien ne limite les tentatives d'authentification, un attaquant pourrait tester des milliers de mots de passe sur le compte d'un conducteur jusqu'à deviner le bon.

#### XSS (Cross-Site Scripting)
L'attaquant injecte du **code JavaScript malveillant** dans une page web (souvent via un champ de formulaire mal protégé), qui s'exécute ensuite dans le navigateur d'autres utilisateurs.

> Sur la plateforme : si le champ `nom` d'un conducteur n'est pas nettoyé et qu'un futur frontend l'affiche tel quel, un attaquant pourrait inscrire un script malveillant comme nom.

#### CSRF (Cross-Site Request Forgery)
L'attaquant piège un utilisateur déjà authentifié pour qu'il envoie, **à son insu**, une requête vers l'application (via un lien ou un site piégé), en utilisant sa session active.

> Exemple : un conducteur authentifié clique sur un lien piégé qui déclenche, sans qu'il le sache, une requête de suppression sur un de ses véhicules.

#### Session fixation
L'attaquant force la victime à utiliser un **identifiant de session qu'il connaît déjà**, puis attend qu'elle s'authentifie, pour ensuite utiliser cette même session et usurper son identité.

#### Vol de session
L'attaquant **intercepte** l'identifiant de session d'un utilisateur légitime (par exemple en écoutant le réseau si la connexion n'est pas chiffrée), et l'utilise pour se faire passer pour lui, sans connaître son mot de passe.

### A.3 Importance de HTTPS

HTTPS chiffre toutes les communications entre le client et le serveur. Sans HTTPS, toutes les données (mots de passe, headers d'authentification, données personnelles) circulent **en clair** sur le réseau et peuvent être interceptées.

> Sur la plateforme : avec Basic Auth, le header `Authorization` contient l'email et le mot de passe encodés en Base64 (pas chiffrés, juste encodés). Sans HTTPS, n'importe qui intercepte le trafic réseau peut décoder ce header et récupérer les identifiants en clair.

**Point clé** : Basic Auth n'est sûr **que** combiné à HTTPS. Sans HTTPS, Basic Auth est une faille de sécurité majeure.

### A.4 Principes de sécurité moderne

#### Defense in Depth (défense en profondeur)
Ne jamais compter sur **une seule** barrière de sécurité. On empile plusieurs couches de protection, pour que si une couche est contournée, les suivantes bloquent quand même l'attaque.

> Sur la plateforme : authentification (Basic Auth) + autorisation (rôles) + validation des données (Bean Validation) + hachage des mots de passe (BCrypt) + HTTPS = plusieurs couches indépendantes.

#### Principe du moindre privilège
Chaque utilisateur (ou composant) ne doit avoir **que** les droits strictement nécessaires à son usage, jamais plus.

> Sur la plateforme : un `CONDUCTEUR` n'a pas le droit d'appeler les endpoints réservés aux passagers (réservation), et inversement.

### A.5 Nécessité d'une sécurité Backend dans les API REST

Une API REST est souvent appelée par plusieurs types de clients (app mobile, frontend web, Postman, scripts externes). On ne peut **jamais faire confiance au client** pour appliquer les règles de sécurité — un attaquant peut appeler l'API directement sans passer par aucune interface.

> Sur la plateforme actuelle (avant ce brief) : n'importe qui peut appeler `POST /api/reservations` directement via Postman, sans aucune interface, et créer des réservations frauduleuses, ou supprimer des véhicules d'autres conducteurs. C'est pour cela que la sécurité doit être imposée **côté serveur**, jamais seulement côté client.

---

## B - Architecture moderne de Spring Security (Spring 6+)



---

## C - Configuration moderne et gestion des utilisateurs



---

## D - Basic Auth : fonctionnement et sécurisation d'une API



---

## E - CSRF, CORS, sessions et Form Login

