# 📚 LibraryManager

> Application de gestion de bibliothèque en Java — Architecture multicouche, Design Patterns, Multi-threading & Interface Swing

---

## 🗂️ Table des matières

- [Présentation du projet](#-présentation-du-projet)
- [Fonctionnalités](#-fonctionnalités)
- [Architecture du projet](#-architecture-du-projet)
- [Design Patterns utilisés](#-design-patterns-utilisés)
- [Multi-threading & Concurrence](#-multi-threading--concurrence)
- [Base de données SQLite](#-base-de-données-sqlite)
- [Interface graphique (Swing)](#-interface-graphique-swing)
- [Tests JUnit 5](#-tests-junit-5)
- [Lien avec le cours](#-lien-avec-le-cours)
- [Structure du projet](#-structure-du-projet)
- [Technologies utilisées](#-technologies-utilisées)
- [Installation & Lancement](#-installation--lancement)
- [Auteur](#-auteur)

---

## 📖 Présentation du projet

**LibraryManager** est une application de bureau complète développée en **Java**, permettant la gestion informatisée d'une bibliothèque : catalogue de livres, adhérents, emprunts et retours.

Ce projet a été conçu dans un objectif pédagogique et professionnel : mettre en pratique les concepts avancés de la **Programmation Orientée Objet (POO)**, les **Design Patterns** du GoF, la **programmation concurrente avec les Threads**, la **persistance de données avec SQLite** et les **tests unitaires avec JUnit 5**.

Il constitue également un support concret illustrant les notions de **Socket**, **RMI** et **Threads** étudiées en cours.

---

## ✅ Fonctionnalités

### Gestion du catalogue
- Ajouter, modifier, supprimer un livre (titre, auteur, ISBN, genre, exemplaires disponibles)
- Rechercher un livre par titre, auteur ou ISBN
- Visualiser la liste complète du catalogue

### Gestion des adhérents
- Enregistrer et gérer les membres de la bibliothèque
- Consulter l'historique des emprunts par adhérent
- Statut actif / suspendu

### Gestion des emprunts
- Enregistrer un emprunt avec date de début et date de retour prévue
- Valider le retour d'un livre
- Contrôle automatique de la disponibilité d'un exemplaire
- **Gestion des accès concurrents** : plusieurs agents peuvent emprunter simultanément sans conflit de données

### Tableau de bord
- Vue synthétique : nombre de livres, d'adhérents actifs, d'emprunts en cours et de retards

---

## 🏗️ Architecture du projet

Le projet suit une **architecture multicouche (Layered Architecture)** inspirée du modèle MVC, séparant clairement les responsabilités :

```
┌─────────────────────────────────┐
│        Vue (Swing UI)           │  ← Présentation
├─────────────────────────────────┤
│       Controller Layer          │  ← Coordination des actions
├─────────────────────────────────┤
│        Service Layer            │  ← Logique métier
├─────────────────────────────────┤
│          DAO Layer              │  ← Accès aux données
├─────────────────────────────────┤
│        SQLite Database          │  ← Persistance
└─────────────────────────────────┘
```

### Couche DAO (Data Access Object)
Chaque entité métier possède son propre DAO encapsulant toutes les opérations CRUD vers la base de données SQLite. Les DAO implémentent une interface générique `IDao<T>` garantissant un contrat commun :

```java
public interface IDao<T> {
    void save(T entity);
    Optional<T> findById(int id);
    List<T> findAll();
    void update(T entity);
    void delete(int id);
}
```

### Couche Service
Les services orchestrent la logique métier (vérification de disponibilité, calcul des pénalités de retard, règles d'emprunt...) et font le lien entre les contrôleurs et les DAO. Ils sont découplés de la couche de présentation.

### Couche Controller
Les contrôleurs reçoivent les actions utilisateur depuis la vue Swing, délèguent au service approprié et notifient la vue du résultat via le pattern **Observer**.

---

## 🧩 Design Patterns utilisés

### 1. Singleton — `DatabaseConnection`
La connexion à la base de données SQLite est gérée via un **Singleton thread-safe** utilisant le double-checked locking. Une seule instance de connexion existe durant tout le cycle de vie de l'application, évitant les connexions redondantes et les fuites de ressources.

```java
public class DatabaseConnection {
    private static volatile DatabaseConnection instance;

    private DatabaseConnection() { /* connexion SQLite */ }

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnection.class) {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }
}
```

### 2. Observer — Notifications en temps réel
Le pattern **Observer** est utilisé pour la communication entre la couche service et les composants de l'interface graphique. Lorsqu'un emprunt est enregistré, tous les panneaux Swing abonnés (tableau de bord, liste des emprunts, état du catalogue) se mettent à jour automatiquement sans couplage fort.

```java
public interface LibraryObserver {
    void onBorrowRegistered(BorrowEvent event);
    void onBookReturned(BorrowEvent event);
    void onCatalogUpdated();
}
```

### 3. Strategy — Calcul des pénalités de retard
Le calcul du montant des pénalités de retard est délégué à une stratégie interchangeable. Il est ainsi possible de changer la politique de pénalité (tarif fixe, tarif progressif, exonération pour certains profils) sans modifier la logique d'emprunt.

```java
public interface PenaltyStrategy {
    double calculate(long daysLate);
}

public class FixedPenaltyStrategy implements PenaltyStrategy { ... }
public class ProgressivePenaltyStrategy implements PenaltyStrategy { ... }
```

---

## ⚙️ Multi-threading & Concurrence

La gestion des emprunts en environnement multi-utilisateur est l'un des points techniques clés du projet.

### Problème résolu
Dans un contexte où plusieurs guichetiers utilisent l'application simultanément, deux agents pourraient emprunter le dernier exemplaire disponible d'un même livre au même instant, entraînant un état incohérent.

### Solution implémentée

**`synchronized`** est utilisé au niveau des méthodes critiques de la couche service pour les scénarios simples :

```java
public synchronized boolean borrowBook(int bookId, int memberId) {
    // Vérification et mise à jour atomiques
}
```

**`ReentrantLock`** est utilisé pour les scénarios plus complexes nécessitant un contrôle fin (timeout, interruption, sections critiques multiples) :

```java
private final ReentrantLock borrowLock = new ReentrantLock();

public boolean tryBorrowBook(int bookId, int memberId) {
    if (borrowLock.tryLock(500, TimeUnit.MILLISECONDS)) {
        try {
            // Logique d'emprunt protégée
        } finally {
            borrowLock.unlock();
        }
    }
}
```

**`ExecutorService`** est utilisé pour les tâches de fond (envoi de rappels de retour, scan des retards) sans bloquer l'interface utilisateur :

```java
ExecutorService scheduler = Executors.newScheduledThreadPool(2);
```

### Garanties offertes
- **Atomicité** : vérification et décrémentation du stock se font en une opération indivisible
- **Visibilité** : les variables partagées sont déclarées `volatile` ou protégées par des locks
- **Liveness** : utilisation de `tryLock` avec timeout pour éviter les deadlocks

---

## 🗄️ Base de données SQLite

SQLite est utilisé pour la persistance locale, sans nécessiter de serveur de base de données externe. La bibliothèque **SQLite JDBC** assure la connexion depuis Java.

### Schéma de la base de données

```sql
CREATE TABLE books (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    title       TEXT NOT NULL,
    author      TEXT NOT NULL,
    isbn        TEXT UNIQUE,
    genre       TEXT,
    total_copies INTEGER DEFAULT 1,
    available_copies INTEGER DEFAULT 1
);

CREATE TABLE members (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name  TEXT NOT NULL,
    last_name   TEXT NOT NULL,
    email       TEXT UNIQUE,
    status      TEXT DEFAULT 'ACTIVE',
    registered_at DATE
);

CREATE TABLE borrows (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    book_id     INTEGER REFERENCES books(id),
    member_id   INTEGER REFERENCES members(id),
    borrow_date DATE NOT NULL,
    due_date    DATE NOT NULL,
    return_date DATE,
    penalty     REAL DEFAULT 0.0
);
```

---

## 🖥️ Interface graphique (Swing)

L'interface est développée avec **Java Swing** et organisée en panneaux onglets (`JTabbedPane`) :

| Onglet | Description |
|---|---|
| 📊 Tableau de bord | Vue synthétique des indicateurs clés |
| 📚 Catalogue | Liste, recherche, ajout/modification de livres |
| 👤 Adhérents | Gestion des membres de la bibliothèque |
| 🔄 Emprunts | Enregistrement et suivi des emprunts/retours |
| ⏰ Retards | Liste des emprunts en retard avec pénalités |

Les mises à jour de l'interface depuis des threads de fond respectent la contrainte Swing d'exécution sur l'**Event Dispatch Thread (EDT)** via `SwingUtilities.invokeLater()`.

---

## 🧪 Tests JUnit 5

Les tests couvrent les couches Service et DAO avec **JUnit 5** et **Mockito** pour l'isolation des dépendances.

### Exemples de cas testés

```java
@Test
void shouldNotAllowBorrowWhenNoCopiesAvailable() {
    // Given
    Book book = new Book("Clean Code", "Martin", 0);
    // When / Then
    assertThrows(NoAvailableCopyException.class,
        () -> borrowService.borrowBook(book.getId(), member.getId()));
}

@Test
void shouldHandleConcurrentBorrowsWithoutCorruption() throws InterruptedException {
    // Simulation de 10 threads tentant d'emprunter le dernier exemplaire
    ExecutorService pool = Executors.newFixedThreadPool(10);
    // ...
    assertEquals(1, successfulBorrows.get());
}
```

### Couverture visée
- ✅ Logique d'emprunt et de retour
- ✅ Calcul des pénalités (toutes les stratégies)
- ✅ Accès concurrents (tests multi-threadés)
- ✅ Opérations CRUD des DAO (base de données en mémoire)
- ✅ Pattern Observer (vérification des notifications)

---

## 🎓 Lien avec le cours

Ce projet constitue une mise en pratique directe des notions abordées dans le module **POO avancée** :

| Notion du cours | Application dans le projet |
|---|---|
| **Threads & Concurrence** | `synchronized`, `ReentrantLock`, `ExecutorService` pour la gestion des emprunts simultanés |
| **RMI (Remote Method Invocation)** | Architecture en couches simulant l'appel distant : le contrôleur invoque les services comme s'ils étaient distants ; le projet peut être étendu pour exposer les services via RMI |
| **Sockets** | Base pour l'extension réseau : les services sont isolés pour permettre une future communication client-serveur via Sockets |
| **BDD** | Persistance SQLite avec JDBC, requêtes préparées, gestion des transactions |
| **Design Patterns** | Singleton, Observer, Strategy issus du GoF |

---

## 📁 Structure du projet

```
LibraryManager/
├── src/
│   ├── main/
│   │   └── java/
│   │       └── com/librarymanager/
│   │           ├── model/               # Entités métier (Book, Member, Borrow)
│   │           ├── dao/                 # Couche DAO (interfaces + implémentations JDBC)
│   │           ├── service/             # Logique métier
│   │           ├── controller/          # Contrôleurs Swing
│   │           ├── view/                # Panneaux et composants Swing
│   │           ├── pattern/
│   │           │   ├── observer/        # Interfaces et implémentations Observer
│   │           │   └── strategy/        # Stratégies de calcul des pénalités
│   │           ├── thread/              # Tâches concurrentes (rappels, scan retards)
│   │           ├── db/                  # Connexion SQLite (Singleton) + initialisation
│   │           └── Main.java            # Point d'entrée de l'application
│   └── test/
│       └── java/
│           └── com/librarymanager/
│               ├── service/             # Tests des services
│               ├── dao/                 # Tests des DAO (SQLite in-memory)
│               └── thread/              # Tests de concurrence
├── resources/
│   └── library.db                       # Base SQLite (générée au premier lancement)
├── pom.xml                              # Dépendances Maven
└── README.md
```

---

## 🛠️ Technologies utilisées

| Technologie | Version | Rôle |
|---|---|---|
| Java | 17 | Langage principal |
| Java Swing | JDK intégré | Interface graphique |
| SQLite JDBC | 3.45+ | Persistance des données |
| JUnit 5 | 5.10 | Tests unitaires |
| Mockito | 5.x | Mocking pour les tests |
| Maven | 3.x | Gestion des dépendances |

---

## 🚀 Installation & Lancement

### Prérequis
- Java 17 ou supérieur
- Maven 3.x

### Cloner le projet
```bash
git clone https://github.com/<votre-username>/LibraryManager.git
cd LibraryManager
```

### Compiler et lancer
```bash
mvn clean compile
mvn exec:java -Dexec.mainClass="com.librarymanager.Main"
```

### Lancer les tests
```bash
mvn test
```

> La base de données SQLite `library.db` est créée automatiquement dans le dossier `resources/` au premier lancement.

---

## 👤 Auteur

Développé par **[Sami Ben Njima AKA Zectron]**  
Étudiant en informatique — Module POO avancée (Threads · RMI · Socket · BDD)

[![GitHub](https://img.shields.io/badge/GitHub-Zectron-181717?logo=github)](https://github.com/SamiBenNjima/)