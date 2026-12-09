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

### B.1 Les composants qui interceptent la requête

#### DelegatingFilterProxy
C'est le **point d'entrée** entre le serveur web (Tomcat) et Spring. Tomcat ne connaît que des `jakarta.servlet.Filter` classiques ; `DelegatingFilterProxy` est un filtre Servlet standard qui **délègue** le traitement à un bean Spring nommé `springSecurityFilterChain`. Il fait le pont entre le monde "Servlet pur" et le monde "beans Spring".

#### FilterChainProxy
C'est le bean vers lequel `DelegatingFilterProxy` délègue. Il contient en réalité **une ou plusieurs** `SecurityFilterChain` (une par motif d'URL si l'application en définit plusieurs). Pour chaque requête entrante, il choisit la première `SecurityFilterChain` dont le `securityMatcher` correspond à l'URL, et lui transmet la requête.

#### SecurityFilterChain
C'est la chaîne concrète de filtres de sécurité qui va s'appliquer (authentification, vérification des autorisations, gestion CORS, etc.). Sur la plateforme de covoiturage, on définit **un seul** `SecurityFilterChain`, qui s'applique à toutes les routes et active Basic Auth + les règles d'autorisation (`authorizeHttpRequests`).

### B.2 Les composants qui vérifient l'identité

#### AuthenticationManager
Interface centrale qui reçoit une demande d'authentification (objet `Authentication` non vérifié, contenant par exemple l'email et le mot de passe fournis) et renvoie soit un `Authentication` **vérifié**, soit lève une exception. Il ne fait pas la vérification lui-même : il **délègue** à un ou plusieurs `AuthenticationProvider`.

#### AuthenticationProvider
Composant qui sait vérifier **un type précis** d'authentification. Pour Basic Auth avec mot de passe, Spring Security fournit `DaoAuthenticationProvider`, qui :
1. Appelle le `UserDetailsService` pour récupérer l'utilisateur correspondant à l'identifiant fourni
2. Compare le mot de passe fourni avec le mot de passe haché stocké, via le `PasswordEncoder`

#### UserDetailsService / UserDetails
- `UserDetailsService` : interface avec une seule méthode, `loadUserByUsername(String username)`, qui va chercher un utilisateur dans une source de données (base, mémoire, LDAP...).
- `UserDetails` : interface qui représente un utilisateur du point de vue de la sécurité (username, mot de passe haché, autorités/rôles, compte actif ou non...).

> Sur la plateforme : `UtilisateurDetailsService` implémente `UserDetailsService` et va chercher l'entité `Utilisateur` dans PostgreSQL via `UtilisateurRepository.findByEmail(...)`, puis construit un objet `UserDetails` à partir de ses champs `email`, `motDePasse` (déjà haché) et `role`.

#### PasswordEncoder
Interface responsable de hacher un mot de passe en clair et de vérifier si un mot de passe en clair correspond à un hash déjà stocké. Sur la plateforme, l'implémentation utilisée est `BCryptPasswordEncoder` (voir section C.3).

### B.3 Où est stockée l'identité une fois vérifiée

#### SecurityContext / SecurityContextHolder
Une fois l'authentification réussie, Spring Security stocke l'objet `Authentication` (qui représente l'utilisateur authentifié) dans un `SecurityContext`. Celui-ci est lui-même accessible via `SecurityContextHolder`, une classe utilitaire statique qui permet, **à tout moment du traitement de la requête**, de récupérer "qui est l'utilisateur actuellement authentifié", par exemple dans un Controller ou un Service, sans avoir à le repasser en paramètre partout.

> En mode STATELESS (notre cas, API REST sans session), le `SecurityContext` est reconstruit **à chaque requête** à partir du header `Authorization`, puis jeté à la fin de la requête — il n'est jamais conservé entre deux appels.

### B.4 Différence roles / authorities

- **Authority** (autorité) : une permission précise, en général une chaîne de caractères libre, par exemple `"ROLE_CONDUCTEUR"` ou `"CAN_DELETE_VEHICULE"`.
- **Role** (rôle) : un **cas particulier** d'authority, par convention toujours préfixé par `"ROLE_"`. Spring Security traite les rôles comme des authorities un peu spéciales : quand on écrit `.hasRole("CONDUCTEUR")` dans la configuration, Spring Security ajoute lui-même le préfixe `"ROLE_"` en interne et cherche une authority nommée `"ROLE_CONDUCTEUR"`.

> Sur la plateforme : `UtilisateurDetailsService` construit l'authority `"ROLE_" + utilisateur.getRole().name()`, ce qui donne `"ROLE_CONDUCTEUR"` ou `"ROLE_PASSAGER"`. On pourra ainsi, dans une évolution future, écrire des règles comme `.requestMatchers("/api/trajets").hasRole("CONDUCTEUR")`.

### B.5 Disparition de WebSecurityConfigurerAdapter

Avant Spring Security 5.7, la configuration se faisait en **héritant** d'une classe abstraite :

```java
// Ancienne approche, dépréciée puis supprimée
public class OldSecurityConfig extends WebSecurityConfigurerAdapter {
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.authorizeRequests().anyRequest().authenticated();
    }
}
```

Cette classe a été **dépréciée** dans Spring Security 5.7, puis **totalement supprimée** à partir de Spring Security 6 (utilisé par Spring Boot 3). La nouvelle approche, utilisée sur la plateforme, consiste à **déclarer un bean** `SecurityFilterChain` dans une classe annotée `@Configuration`, sans hériter de rien :

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated());
    return http.build();
}
```

**Pourquoi ce changement ?** L'approche par héritage forçait une seule configuration possible par application (une seule sous-classe) et rendait les tests plus difficiles. L'approche par bean permet de déclarer **plusieurs** `SecurityFilterChain` (chacune avec son propre `securityMatcher` pour un ensemble d'URL), et s'aligne avec le style de configuration par composition utilisé partout ailleurs dans Spring Boot moderne.

### B.6 Schéma du flux d'une requête sécurisée

```mermaid
sequenceDiagram
    participant Client
    participant DFP as DelegatingFilterProxy
    participant FCP as FilterChainProxy
    participant SFC as SecurityFilterChain
    participant BAF as BasicAuthenticationFilter
    participant AM as AuthenticationManager
    participant AP as AuthenticationProvider
    participant UDS as UserDetailsService
    participant DB as PostgreSQL
    participant SCH as SecurityContextHolder
    participant C as Controller

    Client->>DFP: Requête HTTP + header Authorization
    DFP->>FCP: délègue
    FCP->>SFC: sélectionne la bonne chaîne
    SFC->>BAF: transmet à la chaîne de filtres
    BAF->>AM: authenticate(identifiants extraits)
    AM->>AP: délègue la vérification
    AP->>UDS: loadUserByUsername(email)
    UDS->>DB: findByEmail(email)
    DB-->>UDS: Utilisateur (mot de passe haché, rôle)
    UDS-->>AP: UserDetails
    AP->>AP: compare le mot de passe (PasswordEncoder)
    AP-->>AM: Authentication vérifiée
    AM-->>BAF: Authentication vérifiée
    BAF->>SCH: stocke dans SecurityContext
    BAF->>C: requête autorisée à continuer
    C-->>Client: réponse HTTP (200, 201, etc.)
```

---

## C - Configuration moderne et gestion des utilisateurs

### C.1 Le bean SecurityFilterChain

C'est le bean central de toute la configuration (voir aussi B.3). Il est construit à partir d'un objet `HttpSecurity`, configuré de façon **fluide** (chaînage de méthodes), puis "figé" via `.build()` :

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/auth/**").permitAll()
            .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
            .anyRequest().authenticated())
        .httpBasic(basic -> {});
    return http.build();
}
```

### C.2 Les quatre réglages de HttpSecurity utilisés

| Réglage | Rôle | Choix fait sur la plateforme |
|---|---|---|
| `authorizeHttpRequests` | Définit, route par route, qui a le droit d'y accéder | `/api/auth/**` et Swagger публиc, le reste `authenticated()` |
| `csrf` | Active/désactive la protection contre les attaques CSRF | **Désactivé** : API stateless, pas de session à protéger (voir E.1) |
| `cors` | Définit quelles origines externes peuvent appeler l'API depuis un navigateur | Non configuré explicitement dans ce brief (voir E.2 pour la théorie) |
| `sessionManagement` | Définit si Spring Security peut créer/utiliser une session HTTP | `STATELESS` : aucune session, chaque requête s'authentifie elle-même |

### C.3 PasswordEncoder : BCrypt en détail

#### Hachage
Le hachage est une fonction **à sens unique** : on peut transformer un mot de passe en une empreinte (hash), mais il est (en pratique) impossible de retrouver le mot de passe original à partir du hash seul.

#### Salage
BCrypt ajoute automatiquement un **sel** (une valeur aléatoire) avant de hacher le mot de passe, et stocke ce sel **à l'intérieur même** du hash final. Conséquence : deux utilisateurs avec le même mot de passe auront des hashs **différents** en base, et un attaquant ne peut pas utiliser une table précalculée de hashs connus (rainbow table) pour retrouver les mots de passe.

Exemple de hash BCrypt réel (tel que stocké dans `utilisateurs.mot_de_passe`) :
```
$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoxifsg2S9FW6WlXuzyS
```
- `$2a$` : version de l'algorithme BCrypt
- `10` : coût (nombre de tours de hachage, `2^10`)
- le reste combine le sel et le hash du mot de passe

#### Méthode matches()
Pour vérifier un mot de passe, on ne hache **jamais** le mot de passe fourni puis on ne compare **jamais** directement deux chaînes avec `.equals()`. On utilise toujours :

```java
passwordEncoder.matches(motDePasseEnClairFourni, hashStockeEnBase);
```

`matches()` extrait le sel du hash stocké, hache le mot de passe fourni avec ce même sel, et compare les résultats. C'est `DaoAuthenticationProvider` qui appelle cette méthode automatiquement en interne lors de l'authentification — on ne l'appelle jamais soi-même dans le code métier.

### C.4 Gestion des utilisateurs : deux approches possibles

#### InMemoryUserDetailsManager
Implémentation de `UserDetailsService` fournie par Spring Security, qui stocke les utilisateurs **en mémoire**, codés en dur dans la configuration :

```java
@Bean
public UserDetailsService users() {
    UserDetails user = User.builder()
        .username("demo")
        .password(passwordEncoder().encode("password"))
        .roles("CONDUCTEUR")
        .build();
    return new InMemoryUserDetailsManager(user);
}
```

Utile pour des prototypes rapides ou des tests, mais **inadapté** dès qu'on a de vrais comptes persistants : les utilisateurs disparaissent au redémarrage de l'application, et il est impossible d'en ajouter dynamiquement (inscription).

#### UserDetailsService personnalisé (approche retenue sur la plateforme)
Comme vu en B.2, `UtilisateurDetailsService` implémente `UserDetailsService` en allant chercher les utilisateurs dans PostgreSQL via `UtilisateurRepository`. C'est la seule approche compatible avec une vraie fonctionnalité d'inscription où les utilisateurs doivent persister.

### C.5 Bonnes pratiques appliquées

- Le mot de passe en clair n'est **jamais stocké**, uniquement son hash BCrypt (`passwordEncoder.encode(...)` appelé une seule fois, à l'inscription).
- Le mot de passe n'apparaît **jamais** dans une réponse API : `UtilisateurResponseDTO` ne possède tout simplement aucun champ pour ça.
- Le mot de passe n'est **jamais journalisé** (aucun `log.info`/`log.warn` du projet n'affiche `dto.motDePasse()` ou l'entité `Utilisateur` complète).

### C.6 Schéma du pipeline de vérification des identifiants

```mermaid
flowchart LR
    A[Requête avec header Authorization Basic] --> B[BasicAuthenticationFilter décode Base64]
    B --> C[email + mot de passe en clair extraits]
    C --> D[AuthenticationManager.authenticate]
    D --> E[DaoAuthenticationProvider]
    E --> F[UserDetailsService.loadUserByUsername email]
    F --> G[(PostgreSQL table utilisateurs)]
    G --> H[UserDetails: email, hash BCrypt, rôle]
    H --> I{PasswordEncoder.matches mot de passe fourni, hash}
    I -- oui --> J[Authentication réussie, SecurityContext rempli]
    I -- non --> K[AuthenticationException -> 401]
```

---

## D - Basic Auth : fonctionnement et sécurisation d'une API

### D.1 Définition et format du header

Basic Auth (RFC 7617) est le mécanisme d'authentification HTTP le plus simple : le client envoie ses identifiants (email + mot de passe) dans **chaque requête**, via le header `Authorization`, au format :

```
Authorization: Basic <email:motdepasse encodés en Base64>
```

Exemple concret pour `hamid.test@covoiturage.com` / `motdepasse123` :
1. On concatène `"hamid.test@covoiturage.com:motdepasse123"`
2. On encode cette chaîne en Base64 → `aGFtaWQudGVzdEBjb3ZvaXR1cmFnZS5jb206bW90ZGVwYXNzZTEyMw==`
3. Le header final envoyé est :
```
Authorization: Basic aGFtaWQudGVzdEBjb3ZvaXR1cmFnZS5jb206bW90ZGVwYXNzZTEyMw==
```

### D.2 Encodage Base64 : fonctionnement et différence avec le chiffrement

**Encodage** : transformation **réversible** et **publique** d'une donnée dans un autre format, sans aucune clé secrète. Base64 sert uniquement à représenter des données binaires/texte sous une forme compatible avec le transport HTTP (le header `Authorization` doit être une chaîne de caractères ASCII simple). **N'importe qui** peut décoder du Base64 instantanément, sans rien connaître de secret — ce n'est pas une protection, juste un format.

**Chiffrement** : transformation qui nécessite une **clé secrète** pour être inversée. Sans cette clé, les données chiffrées sont illisibles.

> Conséquence directe : le header Basic Auth n'est **pas protégé** en lui-même. N'importe qui interceptant ce header peut le décoder en une fraction de seconde et lire l'email et le mot de passe en clair.

### D.3 Pourquoi Basic Auth doit être utilisé uniquement via HTTPS

Comme vu en D.2, le Base64 ne protège rien. La **seule** protection contre l'interception vient de **HTTPS**, qui chiffre **l'intégralité** de la communication (y compris les headers) entre le client et le serveur. Sans HTTPS, envoyer des identifiants via Basic Auth revient à les envoyer **en clair** sur le réseau.

> Sur la plateforme : en développement local (`http://localhost:8080`), ce risque est limité au réseau de la machine. En production, l'application **devrait obligatoirement** être exposée uniquement en HTTPS avant d'activer Basic Auth.

### D.4 Rôle du BasicAuthenticationFilter

C'est le filtre, au sein de la `SecurityFilterChain`, activé par `.httpBasic(...)` dans la configuration. À chaque requête entrante :
1. Il regarde si un header `Authorization: Basic ...` est présent
2. Si oui, il **décode** le Base64 pour extraire l'email et le mot de passe
3. Il construit un objet `Authentication` non vérifié et le transmet à l'`AuthenticationManager`
4. Selon le résultat (succès ou échec), il laisse la requête continuer vers le Controller, ou interrompt avec un **401 Unauthorized** (accompagné d'un header `WWW-Authenticate: Basic`, ce qui déclenche la popup de connexion native du navigateur)

### D.5 Limites de Basic Auth dans un contexte professionnel moderne

- Les identifiants sont renvoyés à **chaque requête** : plus de surface d'exposition que des mécanismes qui n'envoient le mot de passe qu'une seule fois (comme un login classique suivi d'un jeton)
- **Aucune expiration** : un identifiant/mot de passe valide reste valide indéfiniment, il n'y a pas de notion de session à durée limitée
- **Aucune révocation immédiate** : impossible de "déconnecter" un client à distance sans changer le mot de passe
- Pas adapté aux architectures modernes avec plusieurs services (microservices), où un jeton (JWT) transporte plus d'informations (rôles, expiration) sans réinterroger la base à chaque requête
- Risque élevé si HTTPS n'est pas strictement imposé (voir D.3)

> **Conclusion pour la plateforme** : Basic Auth est adapté à cette phase du projet (mise en place rapide d'une première couche de sécurité, formation aux mécanismes fondamentaux de Spring Security), mais une évolution future vers un mécanisme par jeton (JWT) serait recommandée pour une mise en production réelle.

### D.6 Schéma du header Authorization encodé

```mermaid
flowchart LR
    A["email:motdepasse en clair\nhamid.test@covoiturage.com:motdepasse123"] -->|Encodage Base64| B["aGFtaWQudGVzdEBjb3ZvaXR1cmFnZS5jb206bW90ZGVwYXNzZTEyMw=="]
    B -->|Préfixe 'Basic '| C["Authorization: Basic aGFtaWQudGVzdEBjb3ZvaXR1cmFnZS5jb206bW90ZGVwYXNzZTEyMw=="]
    C -->|Envoyé dans chaque requête HTTP| D[Serveur Spring Boot]
```

### D.7 Schéma du flux complet d'authentification Basic Auth

```mermaid
flowchart TD
    A[Client prépare email:motdepasse] --> B[Encodage Base64]
    B --> C[Header Authorization: Basic xxx ajouté à la requête]
    C --> D[Requête envoyée vers l'API]
    D --> E[BasicAuthenticationFilter décode le header]
    E --> F[AuthenticationManager vérifie via UserDetailsService + PostgreSQL]
    F -->|Valide| G[SecurityContext rempli, requête transmise au Controller]
    F -->|Invalide| H[401 Unauthorized + header WWW-Authenticate: Basic]
    G --> I[Réponse métier normale: 200, 201...]
```

---

## E - CSRF, CORS, sessions et Form Login

> Cette section est **uniquement théorique** : ces mécanismes ne sont pas implémentés dans le mini POC Basic Auth de la plateforme (qui est stateless), mais leur compréhension est nécessaire pour justifier les choix de configuration faits (notamment la désactivation de CSRF).

### E.1 CSRF (Cross-Site Request Forgery)

**Fonctionnement de l'attaque** : un utilisateur est connecté à une application **avec session** (un cookie `JSESSIONID` prouve son identité à chaque requête, automatiquement envoyé par le navigateur). Un attaquant l'amène à visiter une page piégée (un autre site), qui déclenche en arrière-plan une requête vers l'application légitime. Le navigateur de la victime joint **automatiquement** son cookie de session à cette requête, qui est donc exécutée avec les droits de la victime, à son insu.

**Le token CSRF** : pour se protéger, l'application génère un jeton unique, imprévisible, associé à la session de l'utilisateur, et l'exige dans chaque requête qui modifie des données (formulaire HTML avec un champ caché contenant ce jeton). Un attaquant externe ne peut pas connaître ce jeton, donc sa requête forgée est rejetée.

**Pourquoi CSRF est désactivé sur la plateforme** : CSRF exploite spécifiquement le mécanisme de **session + cookie automatique du navigateur**. Sur une API REST stateless comme celle de la plateforme, il n'y a **ni session, ni cookie** : chaque requête doit fournir explicitement son authentification (header `Authorization`), ce qu'un site tiers ne peut pas faire automatiquement comme il le ferait avec un cookie. La protection CSRF n'a donc plus d'objet à protéger, et la désactiver est la pratique standard recommandée par la documentation officielle de Spring Security pour les API stateless.

### E.2 CORS (Cross-Origin Resource Sharing)

**Same-Origin Policy** : règle de sécurité imposée par les navigateurs, qui empêche par défaut une page web chargée depuis une origine (ex: `https://monsite.com`) d'appeler en JavaScript une API hébergée sur une **autre** origine (ex: `https://api.covoiturage.com`), sauf autorisation explicite.

**Origines et méthodes autorisées** : le serveur peut déclarer explicitement quelles origines (domaines), quelles méthodes HTTP (GET, POST...) et quels headers sont autorisés à appeler l'API depuis un navigateur, via des headers de réponse comme `Access-Control-Allow-Origin`.

**Requête preflight OPTIONS** : pour certaines requêtes "non simples" (par exemple avec un header personnalisé, ou une méthode comme PUT/DELETE), le navigateur envoie **d'abord** une requête `OPTIONS` au serveur pour demander "est-ce que cette requête réelle serait autorisée ?", avant d'envoyer la vraie requête. Le serveur répond avec les règles CORS, et le navigateur n'envoie la requête réelle que si c'est autorisé.

> Sur la plateforme : CORS n'a pas encore été configuré explicitement dans ce brief (aucun frontend web n'appelle l'API pour l'instant), mais ce sera nécessaire dès qu'un frontend JavaScript sur un domaine différent devra appeler l'API.

### E.3 Sessions

**JSESSIONID** : identifiant de session généré par le serveur (Tomcat), transmis au client via un cookie, qui permet au serveur de retrouver l'état associé à cet utilisateur entre deux requêtes (dans une application **avec état**, à l'opposé de l'approche stateless de la plateforme).

**Protection contre la session fixation** : bonne pratique qui consiste à **régénérer** l'identifiant de session au moment où l'utilisateur s'authentifie avec succès, plutôt que de réutiliser un identifiant de session existant (potentiellement connu d'un attaquant avant l'authentification).

**Remember-me** : mécanisme optionnel qui permet à un utilisateur de rester connecté au-delà de la durée de vie normale de sa session (via un cookie à plus longue durée de vie, généralement un jeton signé).

**Logout** : opération qui invalide la session côté serveur et supprime le cookie côté client.

> Sur la plateforme : aucun de ces mécanismes n'est utilisé, car l'API est **stateless** — il n'y a pas de session à fixer, à régénérer, à "se souvenir" ou à détruire. L'équivalent du "logout" en Basic Auth stateless est simplement : le client arrête d'envoyer le header `Authorization`.

### E.4 Form Login

**Fonctionnement** : mécanisme d'authentification classique par **formulaire HTML**, activé via `.formLogin()` dans la configuration Spring Security.

- **UsernamePasswordAuthenticationFilter** : filtre qui intercepte la soumission du formulaire de connexion (généralement un `POST` vers `/login`), en extrait `username`/`password`, et déclenche l'authentification de la même façon que `BasicAuthenticationFilter` (via `AuthenticationManager` → `AuthenticationProvider` → `UserDetailsService`).
- **SecurityContext stocké en session** : contrairement à Basic Auth (où l'identité est reconstruite à chaque requête), Form Login stocke le `SecurityContext` dans la **session HTTP** une fois l'authentification réussie, donc l'utilisateur n'a pas besoin de renvoyer ses identifiants à chaque requête suivante — seul le cookie `JSESSIONID` est nécessaire.
- **Redirections loginSuccess / loginFailure** : Form Login redirige l'utilisateur vers une page de succès après connexion, ou vers une page d'erreur en cas d'échec — un comportement pensé pour des applications web avec interface, pas pour une API REST consommée par des clients variés.

### E.5 Différence Form Login (stateful) vs Basic Auth (stateless)

| Critère | Form Login | Basic Auth |
|---|---|---|
| Où sont envoyés les identifiants | Une seule fois, au moment du login | À **chaque** requête |
| État conservé côté serveur | Oui, via la session (`JSESSIONID`) | Non (sur la plateforme, configuré en STATELESS) |
| Adapté à | Applications web avec interface HTML | API REST consommées par divers clients |
| Protection CSRF nécessaire | Oui (session + cookie automatique) | Non (pas de session à détourner) |
| Choix fait sur la plateforme | Non utilisé | **Utilisé**, conforme au brief |

### E.6 Schéma illustrant Form Login, AuthenticationManager, AuthenticationProvider, Session

```mermaid
sequenceDiagram
    participant Client as Navigateur
    participant ULF as UsernamePasswordAuthenticationFilter
    participant AM as AuthenticationManager
    participant AP as AuthenticationProvider
    participant Session as Session HTTP (JSESSIONID)

    Client->>ULF: POST /login (formulaire username/password)
    ULF->>AM: authenticate(...)
    AM->>AP: délègue la vérification
    AP-->>AM: Authentication réussie
    AM-->>ULF: Authentication réussie
    ULF->>Session: stocke le SecurityContext dans la session
    ULF-->>Client: redirection loginSuccess + cookie JSESSIONID

    Note over Client,Session: Requêtes suivantes : seul le cookie JSESSIONID est envoyé,<br/>pas besoin de renvoyer username/password
    Client->>Session: requête suivante avec cookie JSESSIONID
    Session-->>Client: utilisateur déjà authentifié, pas de nouvelle vérification
```