# LibraryManager — Overview & Plan de Développement

> Architecture, UML, Design Patterns, Threads — Java 17 + Swing + SQLite

---

## Table des matières

1. [Diagramme de Cas d'Utilisation (Use Case)](#1-diagramme-de-cas-dutilisation-use-case)
2. [Diagramme de Classes (Class Diagram)](#2-diagramme-de-classes-class-diagram)
3. [Diagramme de Séquence (Sequence Diagrams)](#3-diagrammes-de-séquence)
4. [Diagramme d'État (State Diagram)](#4-diagramme-détat)
5. [Diagramme d'Activité (Activity Diagram)](#5-diagramme-dactivité)
6. [Plan de Développement](#6-plan-de-développement)

---

## 1. Diagramme de Cas d'Utilisation (Use Case)

```
┌─────────────────────────────────────────────────────────────────────┐
│                         LibraryManager System                       │
│                                                                     │
│   ┌─────────────────┐          ┌──────────────────────────────┐    │
│   │  Gestion Livres │          │       Gestion Emprunts        │    │
│   │  ─────────────  │          │   ──────────────────────────  │    │
│   │ • Ajouter livre │          │ • Enregistrer emprunt         │    │
│   │ • Modifier livre│          │ • Valider retour              │    │
│   │ • Supprimer     │          │ • Vérifier disponibilité      │    │
│   │ • Rechercher    │          │ • Calculer pénalité           │    │
│   └─────────────────┘          └──────────────────────────────┘    │
│                                                                     │
│   ┌─────────────────┐          ┌──────────────────────────────┐    │
│   │  Gestion Membres│          │        Tableau de Bord        │    │
│   │  ─────────────  │          │   ──────────────────────────  │    │
│   │ • Inscrire      │          │ • Voir statistiques           │    │
│   │ • Suspendre     │          │ • Voir retards                │    │
│   │ • Historique    │          │ • Notifications temps réel    │    │
│   └─────────────────┘          └──────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────┘
              ▲                              ▲
              │                              │
        ┌─────┴──────┐               ┌──────┴─────┐
        │  Bibliothécaire │          │  Administrateur │
        └────────────┘               └────────────┘
```

```plantuml
@startuml UseCase
left to right direction
skinparam packageStyle rectangle

actor Bibliothécaire as B
actor Administrateur as A

A --|> B

rectangle LibraryManager {
  usecase "Ajouter livre"        as UC1
  usecase "Modifier livre"       as UC2
  usecase "Supprimer livre"      as UC3
  usecase "Rechercher livre"     as UC4
  usecase "Inscrire membre"      as UC5
  usecase "Suspendre membre"     as UC6
  usecase "Voir historique"      as UC7
  usecase "Enregistrer emprunt"  as UC8
  usecase "Valider retour"       as UC9
  usecase "Calculer pénalité"    as UC10
  usecase "Voir tableau de bord" as UC11
  usecase "Voir retards"         as UC12
}

B --> UC4
B --> UC7
B --> UC8
B --> UC9
B --> UC11
B --> UC12

A --> UC1
A --> UC2
A --> UC3
A --> UC5
A --> UC6

UC9 ..> UC10 : <<include>>
UC8 ..> UC4  : <<include>>
@enduml
```

---

## 2. Diagramme de Classes (Class Diagram)

```plantuml
@startuml ClassDiagram
skinparam classAttributeIconSize 0

' ─── MODÈLE ───────────────────────────────────────────────
package model {
  class Book {
    - id : int
    - title : String
    - author : String
    - isbn : String
    - genre : String
    - totalCopies : int
    - availableCopies : int
    + isAvailable() : boolean
  }

  class Member {
    - id : int
    - firstName : String
    - lastName : String
    - email : String
    - status : MemberStatus
    - registeredAt : LocalDate
    + isActive() : boolean
  }

  class Borrow {
    - id : int
    - book : Book
    - member : Member
    - borrowDate : LocalDate
    - dueDate : LocalDate
    - returnDate : LocalDate
    - penalty : double
    + isOverdue() : boolean
    + getDaysLate() : long
  }

  enum MemberStatus {
    ACTIVE
    SUSPENDED
  }
}

' ─── DAO ──────────────────────────────────────────────────
package dao {
  interface IDao<T> {
    + save(entity: T) : void
    + findById(id: int) : Optional<T>
    + findAll() : List<T>
    + update(entity: T) : void
    + delete(id: int) : void
  }

  class BookDao implements IDao
  class MemberDao implements IDao
  class BorrowDao implements IDao {
    + findOverdue() : List<Borrow>
    + findByMember(memberId: int) : List<Borrow>
  }
}

' ─── SERVICE ──────────────────────────────────────────────
package service {
  class BookService {
    - bookDao : BookDao
    - observers : List<LibraryObserver>
    + addBook(book: Book) : void
    + searchBooks(query: String) : List<Book>
    + notifyObservers() : void
  }

  class BorrowService {
    - borrowDao : BorrowDao
    - bookDao : BookDao
    - borrowLock : ReentrantLock
    - penaltyStrategy : PenaltyStrategy
    + borrowBook(bookId: int, memberId: int) : boolean
    + returnBook(borrowId: int) : void
    + getOverdueList() : List<Borrow>
  }

  class MemberService {
    - memberDao : MemberDao
    + register(member: Member) : void
    + suspend(memberId: int) : void
    + getBorrowHistory(memberId: int) : List<Borrow>
  }
}

' ─── PATTERN OBSERVER ─────────────────────────────────────
package pattern.observer {
  interface LibraryObserver {
    + onBorrowRegistered(event: BorrowEvent) : void
    + onBookReturned(event: BorrowEvent) : void
    + onCatalogUpdated() : void
  }

  class BorrowEvent {
    - book : Book
    - member : Member
    - timestamp : LocalDateTime
  }
}

' ─── PATTERN STRATEGY ─────────────────────────────────────
package pattern.strategy {
  interface PenaltyStrategy {
    + calculate(daysLate: long) : double
  }

  class FixedPenaltyStrategy implements PenaltyStrategy {
    - ratePerDay : double = 0.5
  }

  class ProgressivePenaltyStrategy implements PenaltyStrategy {
    - baseRate : double
    - multiplier : double
  }
}

' ─── DB (SINGLETON) ────────────────────────────────────────
package db {
  class DatabaseConnection {
    - {static} volatile instance : DatabaseConnection
    - connection : Connection
    - DatabaseConnection()
    + {static} getInstance() : DatabaseConnection
    + getConnection() : Connection
  }
}

' ─── THREAD ───────────────────────────────────────────────
package thread {
  class OverdueScannerTask implements Runnable {
    - borrowService : BorrowService
    - observers : List<LibraryObserver>
    + run() : void
  }

  class NotificationTask implements Runnable {
    - borrow : Borrow
    + run() : void
  }
}

' ─── VUE (Swing) ──────────────────────────────────────────
package view {
  class MainFrame {
    - tabbedPane : JTabbedPane
    + initComponents() : void
  }

  class DashboardPanel implements LibraryObserver
  class CatalogPanel implements LibraryObserver
  class BorrowPanel implements LibraryObserver
  class MemberPanel
  class OverduePanel implements LibraryObserver
}

' ─── RELATIONS ────────────────────────────────────────────
Borrow "1" --> "1" Book
Borrow "1" --> "1" Member
Member --> MemberStatus

BookService --> BookDao
BorrowService --> BorrowDao
BorrowService --> BookDao
BorrowService --> PenaltyStrategy
MemberService --> MemberDao

BookDao --> DatabaseConnection
MemberDao --> DatabaseConnection
BorrowDao --> DatabaseConnection

BookService "1" o-- "0..*" LibraryObserver
BorrowService "1" o-- "0..*" LibraryObserver

DashboardPanel ..|> LibraryObserver
CatalogPanel ..|> LibraryObserver
BorrowPanel ..|> LibraryObserver
OverduePanel ..|> LibraryObserver

MainFrame *-- DashboardPanel
MainFrame *-- CatalogPanel
MainFrame *-- BorrowPanel
MainFrame *-- MemberPanel
MainFrame *-- OverduePanel

@enduml
```

---

## 3. Diagrammes de Séquence

### 3.1 — Enregistrer un emprunt (scénario nominal)

```plantuml
@startuml Sequence_Borrow
actor Bibliothécaire as B
participant BorrowPanel as VP
participant BorrowService as BS
participant BookDao as BD
participant BorrowDao as BRD
participant DatabaseConnection as DB
participant LibraryObserver as OBS

B -> VP : clique "Emprunter"
VP -> BS : borrowBook(bookId, memberId)

BS -> BS : borrowLock.tryLock(500ms)
note right: ReentrantLock — protection concurrence

BS -> BD : findById(bookId)
BD -> DB : SELECT * FROM books WHERE id=?
DB --> BD : ResultSet
BD --> BS : Book

alt book.availableCopies > 0
  BS -> BD : update(book) [availableCopies--]
  BD -> DB : UPDATE books SET available_copies=?
  BS -> BRD : save(newBorrow)
  BRD -> DB : INSERT INTO borrows ...
  BS -> BS : borrowLock.unlock()
  BS -> OBS : onBorrowRegistered(BorrowEvent)
  OBS --> VP : mise à jour UI (SwingUtilities.invokeLater)
  VP --> B : "Emprunt enregistré ✓"
else Aucun exemplaire disponible
  BS -> BS : borrowLock.unlock()
  BS --> VP : NoAvailableCopyException
  VP --> B : "Livre non disponible ✗"
end
@enduml
```

### 3.2 — Retour d'un livre

```plantuml
@startuml Sequence_Return
actor Bibliothécaire as B
participant BorrowPanel as VP
participant BorrowService as BS
participant BorrowDao as BRD
participant BookDao as BD
participant PenaltyStrategy as PS

B -> VP : clique "Retourner"
VP -> BS : returnBook(borrowId)
BS -> BRD : findById(borrowId)
BRD --> BS : Borrow

BS -> BS : borrow.isOverdue() ?

alt Retard détecté
  BS -> PS : calculate(borrow.getDaysLate())
  PS --> BS : montantPénalité
  BS -> BRD : update(borrow) [returnDate + penalty]
else Retour dans les délais
  BS -> BRD : update(borrow) [returnDate]
end

BS -> BD : update(book) [availableCopies++]
BS -> OBS : onBookReturned(BorrowEvent)
OBS --> VP : mise à jour UI
VP --> B : "Retour validé ✓"
@enduml
```

### 3.3 — Scan automatique des retards (Thread de fond)

```plantuml
@startuml Sequence_OverdueScan
participant "ExecutorService\n(ScheduledPool)" as ES
participant OverdueScannerTask as OST
participant BorrowService as BS
participant BorrowDao as BRD
participant LibraryObserver as OBS
participant "SwingUtilities\n.invokeLater" as SW

ES -> OST : run() [toutes les 24h]
OST -> BS : getOverdueList()
BS -> BRD : findOverdue()
BRD --> BS : List<Borrow>
BS --> OST : overdueList

loop Pour chaque emprunt en retard
  OST -> OBS : onOverdueDetected(borrow)
  OBS -> SW : invokeLater(updateUI)
  SW --> "OverduePanel" : rafraîchir la liste
end
@enduml
```

---

## 4. Diagramme d'État

### État d'un Livre

```plantuml
@startuml State_Book
[*] --> Disponible : ajout au catalogue\n(availableCopies > 0)

Disponible --> Emprunté : emprunt enregistré\n[availableCopies == 0]
Emprunté --> Disponible : retour validé\n[availableCopies > 0]
Emprunté --> EnRetard : dueDate dépassée\n[non retourné]
EnRetard --> Disponible : retour tardif\n+ pénalité calculée
Disponible --> Supprimé : suppression\n[aucun emprunt actif]

note right of Emprunté
  availableCopies = 0
  totalCopies inchangé
end note

note right of EnRetard
  Détecté par OverdueScannerTask
  toutes les 24h
end note
@enduml
```

### État d'un Membre

```plantuml
@startuml State_Member
[*] --> Actif : inscription

Actif --> Suspendu : suspension\n(ex: retards répétés)
Suspendu --> Actif : réactivation admin

Actif --> [*] : suppression du compte
Suspendu --> [*] : suppression du compte

note right of Suspendu
  Aucun nouvel emprunt autorisé
  borrowBook() lève MemberSuspendedException
end note
@enduml
```

---

## 5. Diagramme d'Activité

### Processus complet d'emprunt

```plantuml
@startuml Activity_Borrow
start
:Bibliothécaire sélectionne\nun livre et un membre;

:BorrowService.borrowBook() appelé;

fork
  :Acquérir borrowLock\n(tryLock 500ms);
fork again
  :Timeout → retourner false;
end merge

if (Lock acquis ?) then (non)
  :Afficher "Système occupé, réessayez";
  stop
endif

:Charger le livre depuis BookDao;

if (book.availableCopies > 0 ?) then (non)
  :Lever NoAvailableCopyException;
  :Afficher "Livre non disponible";
  :borrowLock.unlock();
  stop
endif

:Vérifier statut du membre;

if (member.isActive() ?) then (non)
  :Lever MemberSuspendedException;
  :Afficher "Membre suspendu";
  :borrowLock.unlock();
  stop
endif

:Décrémenter availableCopies (book);
:Créer et sauvegarder l'emprunt (BorrowDao);
:borrowLock.unlock();

fork
  :Notifier observers\n(onBorrowRegistered);
fork again
  :Soumettre NotificationTask\n(ExecutorService);
end fork

:Mettre à jour l'interface\n(SwingUtilities.invokeLater);

stop
@enduml
```

---

## 6. Plan de Développement

### Phase 1 — Infrastructure & Persistance

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 1.1 | Initialiser le projet Maven (pom.xml) | `pom.xml` |
| 1.2 | Créer les entités métier | `model/Book.java`, `model/Member.java`, `model/Borrow.java`, `model/MemberStatus.java` |
| 1.3 | Implémenter l'interface DAO générique | `dao/IDao.java` |
| 1.4 | Implémenter le Singleton DatabaseConnection | `db/DatabaseConnection.java` |
| 1.5 | Créer le schéma SQLite (init au démarrage) | `db/DatabaseInitializer.java` |
| 1.6 | Implémenter BookDao, MemberDao, BorrowDao | `dao/BookDao.java`, `dao/MemberDao.java`, `dao/BorrowDao.java` |

### Phase 2 — Design Patterns

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 2.1 | Implémenter le pattern Strategy (pénalités) | `pattern/strategy/PenaltyStrategy.java`, `FixedPenaltyStrategy.java`, `ProgressivePenaltyStrategy.java` |
| 2.2 | Implémenter le pattern Observer | `pattern/observer/LibraryObserver.java`, `pattern/observer/BorrowEvent.java` |

### Phase 3 — Couche Service (logique métier + concurrence)

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 3.1 | Implémenter BookService (CRUD + notify) | `service/BookService.java` |
| 3.2 | Implémenter MemberService | `service/MemberService.java` |
| 3.3 | Implémenter BorrowService (synchronized + ReentrantLock) | `service/BorrowService.java` |
| 3.4 | Créer les exceptions métier | `exception/NoAvailableCopyException.java`, `exception/MemberSuspendedException.java` |

### Phase 4 — Threads de fond

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 4.1 | Tâche de scan des retards (ScheduledExecutorService) | `thread/OverdueScannerTask.java` |
| 4.2 | Tâche de notification par email (simulée) | `thread/NotificationTask.java` |
| 4.3 | Gestionnaire du pool de threads | `thread/ThreadManager.java` |

### Phase 5 — Interface Swing

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 5.1 | Fenêtre principale + JTabbedPane | `view/MainFrame.java` |
| 5.2 | Panneau Tableau de bord | `view/DashboardPanel.java` |
| 5.3 | Panneau Catalogue (table, recherche, CRUD) | `view/CatalogPanel.java` |
| 5.4 | Panneau Adhérents | `view/MemberPanel.java` |
| 5.5 | Panneau Emprunts | `view/BorrowPanel.java` |
| 5.6 | Panneau Retards | `view/OverduePanel.java` |
| 5.7 | Dialogs (ajout/modif livre, adhérent) | `view/dialog/BookDialog.java`, `view/dialog/MemberDialog.java` |

### Phase 6 — Tests

| # | Tâche | Classes / Fichiers |
|---|-------|--------------------|
| 6.1 | Tests unitaires BorrowService (mocks Mockito) | `test/service/BorrowServiceTest.java` |
| 6.2 | Tests DAO (SQLite in-memory) | `test/dao/BookDaoTest.java`, `test/dao/BorrowDaoTest.java` |
| 6.3 | Tests concurrence (multi-thread) | `test/thread/ConcurrentBorrowTest.java` |
| 6.4 | Tests Strategy (toutes les stratégies) | `test/pattern/PenaltyStrategyTest.java` |

### Phase 7 — Finalisation

| # | Tâche |
|---|-------|
| 7.1 | Compléter le README.md (nom, GitHub username) |
| 7.2 | Ajouter captures d'écran dans `docs/screenshots/` |
| 7.3 | Initialiser le dépôt Git et push sur GitHub |
| 7.4 | Vérifier badge GitHub Actions CI (optionnel) |

---

## Résumé de l'architecture

```
com/librarymanager/
├── Main.java
├── model/
│   ├── Book.java
│   ├── Member.java
│   ├── Borrow.java
│   └── MemberStatus.java          (enum)
├── dao/
│   ├── IDao.java                  (interface générique)
│   ├── BookDao.java
│   ├── MemberDao.java
│   └── BorrowDao.java
├── service/
│   ├── BookService.java
│   ├── MemberService.java
│   └── BorrowService.java         (synchronized + ReentrantLock)
├── pattern/
│   ├── observer/
│   │   ├── LibraryObserver.java   (interface)
│   │   └── BorrowEvent.java
│   └── strategy/
│       ├── PenaltyStrategy.java   (interface)
│       ├── FixedPenaltyStrategy.java
│       └── ProgressivePenaltyStrategy.java
├── thread/
│   ├── OverdueScannerTask.java    (Runnable — scan 24h)
│   ├── NotificationTask.java      (Runnable — alertes)
│   └── ThreadManager.java         (ScheduledExecutorService)
├── db/
│   ├── DatabaseConnection.java    (Singleton thread-safe)
│   └── DatabaseInitializer.java   (CREATE TABLE au démarrage)
├── exception/
│   ├── NoAvailableCopyException.java
│   └── MemberSuspendedException.java
└── view/
    ├── MainFrame.java
    ├── DashboardPanel.java        (implements LibraryObserver)
    ├── CatalogPanel.java          (implements LibraryObserver)
    ├── MemberPanel.java
    ├── BorrowPanel.java           (implements LibraryObserver)
    ├── OverduePanel.java          (implements LibraryObserver)
    └── dialog/
        ├── BookDialog.java
        └── MemberDialog.java
```

---

## Ordre de développement recommandé

```
Phase 1 (Infrastructure)
    ↓
Phase 2 (Patterns)
    ↓
Phase 3 (Services + Concurrence)   ← cœur du projet
    ↓
Phase 4 (Threads de fond)
    ↓
Phase 5 (Interface Swing)          ← les panels s'abonnent aux services
    ↓
Phase 6 (Tests)
    ↓
Phase 7 (GitHub + Documentation)
```

> **Durée estimée** : 3 à 5 jours de développement à temps plein (environ 25–35 heures).
> Chaque phase est indépendante et testable isolément.
