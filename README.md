# Pungă

**Unde se duc banii tăi, din extrasele de cont, fără internet.**

Pungă este o aplicație Android care citește extrasele de cont BRD în format PDF, găsește tranzacțiile, le pune pe categorii și îți arată lunar cât ai cheltuit, pe ce și cât ai economisit. Totul se întâmplă pe telefon: aplicația nu are permisiunea de internet, iar categorizarea inteligentă rulează pe un model AI local.

---

## Ce face

### Import
- **Extrase BRD în PDF**: alegi unul sau mai multe fișiere deodată (de exemplu, un an întreg).
- **„Trimite către Pungă”**: din Gmail, aplicația BRD sau managerul de fișiere, cu unul sau mai multe atașamente.
- **Verificare automată**: totalul cheltuielilor, al încasărilor și soldul final sunt comparate cu cele tipărite în extras.
- **Fără duplicate**: reimportul aceluiași extras nu adaugă tranzacții de două ori.
- **Textul extrasului păstrat**: lunile pot fi recitite oricând cu un parser îmbunătățit, fără PDF și fără să pierzi corecturile.

### Categorizare
- **Reguli implicite** pentru comercianții obișnuiți (combustibil, utilități, abonamente, supermarket etc.).
- **Regulile tale**: „dacă descrierea conține *bolt* → Bolt (curse)”, cu prioritate față de cele implicite.
- **AI local** (Gemma 3n E4B prin LiteRT-LM) pentru comercianții necunoscuți. Tranzacțiile puse de AI sunt marcate și pot fi verificate.
- **Învățare din corecturi**: după ce muți de două ori același comerciant în aceeași categorie, aplicația îți propune o regulă.
- **Retururile** scad din categoria plății pe care o anulează, nu sunt numărate ca venit.
- **Transferurile** apar separat și nu intră în cheltuieli.

### Rezumate
- **Acasă**: cheltuieli, venituri, sold net și transferuri pe lună, cu un grafic pe categorii.
- **Comparație** între luni, pe categorii.
- **Abonamente detectate**: plățile recurente, totalul lunar și anual, cele care au crescut față de obicei. Poți marca o plată „Nu e abonament”.
- **Etichete** („Vacanță Grecia”, „Renovare”) peste categorii, cu totalul pe fiecare etichetă din toate lunile.
- **Note** pe orice tranzacție. Căutarea găsește și după note și etichete.

### Împărțirea salariului
- **Tab-ul „Salariu”**, separat de extrase: introduci salariul unei luni, iar aplicația îl împarte pe categoriile tale.
- **Regulile tale**: fiecare categorie primește un procent din salariu („Economii 10%”) sau o sumă fixă („Chirie 1.500 lei”).
- **Pe lună** vezi ce primește fiecare categorie și ce a rămas nerepartizat; poți schimba o sumă doar pentru luna respectivă.
- **Total**: cât s-a strâns pe fiecare categorie, pe an sau din toate lunile. Lunile salvate nu se schimbă când modifici regulile.

### Date și siguranță
- **Backup și restaurare** într-un fișier JSON ales de tine.
- **Export CSV** al tuturor tranzacțiilor.
- **Blocare cu amprentă, față sau PIN**, opțională. Previzualizarea din aplicațiile recente nu arată sumele.
- **Fără cont, fără server, fără reclame.** Datele rămân pe telefon.

---

## Cum se folosește

1. **Descarcă extrasul** lunar din aplicația BRD, ca PDF.
2. **Importă-l**: în Pungă apasă **Importă extras → Alege fișiere PDF**, sau din aplicația BRD/Gmail **Trimite → Pungă**.
3. **Verifică rezultatul**: ecranul „Import finalizat” îți spune dacă totalurile se potrivesc cu extrasul și câte tranzacții a categorizat AI-ul.
4. **Corectează ce nu e bine**: în **Tranzacții**, atinge o tranzacție ca să-i schimbi categoria, să adaugi o notă sau etichete. Cu „Aplică pentru toate tranzacțiile de la acest comerciant” se creează o regulă.
5. **Urmărește luna** în **Acasă** și compar-o cu lunile trecute în **Comparație**.

### Modelul AI (opțional)
Fără model, aplicația folosește doar regulile; comercianții necunoscuți rămân „Necategorizați” până îi muți tu.

Pentru categorizarea automată:
1. Descarcă fișierul `.litertlm` al modelului **Gemma 3n E4B** de pe [Hugging Face](https://huggingface.co/google/gemma-3n-E4B-it-litert-lm) (trebuie să accepți licența Gemma).
2. În Pungă: **Setări → Model local → Model neinstalat** și alege fișierul din Descărcări.
3. Opțional, **Testează modelul** rulează câțiva comercianți de probă.

### Setări utile
- **Setări → Categorii și reguli**: regulile tale, cele implicite și regulile sugerate.
- **Setări → Etichete**: totalurile pe etichete.
- **Setări → Date**: backup, restaurare, recitirea extraselor, export CSV.
- **Setări → Securitate**: blocarea cu amprentă.
- **Acasă → Șterge luna**: șterge tranzacțiile unei luni, de exemplu ca să o reimporți.

---

## Tehnic

| | |
|---|---|
| Platformă | Android 8.0+ (minSdk 26) |
| Limbaj și UI | Kotlin, Jetpack Compose, Material 3 |
| Arhitectură | MVVM cu StateFlow, Hilt |
| Bază de date | Room (cu migrări de la v1 la v7) |
| Citire PDF | PdfBox-Android, cu detectarea coloanelor Debit/Credit după poziție |
| AI local | LiteRT-LM cu Gemma 3n E4B |
| Altele | core-splashscreen (splash animat), androidx.biometric |

Structura codului:
- `domain/` — logica fără Android: parserul BRD, categorizarea, rezumatele, detectarea abonamentelor, etichetele.
- `data/` — Room, citirea PDF, modelul AI, setările, backup-ul.
- `ui/` — ecranele Compose și ViewModel-urile, pe funcții.

### Rulare
1. Deschide proiectul în Android Studio și fă Sync.
2. Rulează aplicația pe un telefon sau emulator cu Android 8.0+.
3. Testele unitare (parser, rezumate, reguli sugerate, backup) sunt în `app/src/test` și rulează cu `./gradlew test`.

---

## Limitări
- Deocamdată sunt acceptate **doar extrasele BRD**, ca PDF cu text (nu scanări).
- Datele sunt cele din extrase, deci la zi până la ultimul extras importat, nu în timp real.
- Detectarea abonamentelor e o estimare și are nevoie de cel puțin două luni importate.
