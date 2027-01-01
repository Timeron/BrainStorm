# BrainStorm – instrukcja użytkownika

BrainStorm to program do tworzenia map myśli (mind map) w stylu XMind, z motywem kosmicznym.
Pozwala budować drzewo tematów, opisywać je notatkami, etykietami, linkami, markerami, naklejkami
i ilustracjami, łączyć je relacjami, grupować ramkami i podsumowaniami, a także wymieniać mapy
z programem XMind.

Spis treści

1. [Instalacja i uruchomienie](#1-instalacja-i-uruchomienie)
2. [Okno programu](#2-okno-programu)
3. [Tematy](#3-tematy)
4. [Zaznaczanie i nawigacja](#4-zaznaczanie-i-nawigacja)
5. [Elementy tematu: Notes, Label, Link](#5-elementy-tematu-notes-label-link)
6. [Markers](#6-markers)
7. [Stickers](#7-stickers)
8. [Illustrations](#8-illustrations)
9. [Relationship](#9-relationship)
10. [Summary](#10-summary)
11. [Boundary](#11-boundary)
12. [Widok i motywy](#12-widok-i-motywy)
13. [Pliki: zapis, PNG, XMind](#13-pliki-zapis-png-xmind)
14. [Cofanie zmian](#14-cofanie-zmian)
15. [Menu kontekstowe](#15-menu-kontekstowe)
16. [Skróty klawiszowe](#16-skróty-klawiszowe)
17. [Dla programisty: budowanie i wydania](#17-dla-programisty-budowanie-i-wydania)
18. [Rozwiązywanie problemów](#18-rozwiązywanie-problemów)

---

## 1. Instalacja i uruchomienie

### Wersja gotowa (zip)
1. Pobierz archiwum `BrainStorm-<wersja>.zip` (wydania trafiają do `C:\__Programowanie\__Projekty\__Releases`).
2. Rozpakuj je w dowolnym miejscu, np. `C:\Programy\BrainStorm`.
3. Uruchom `BrainStorm\BrainStorm.exe`.

Program nie wymaga instalacji ani zainstalowanej Javy – środowisko uruchomieniowe jest w katalogu
`runtime`. Aby usunąć program, wystarczy skasować katalog.
Po uruchomieniu w Menedżerze zadań widoczne są dwa procesy `BrainStorm` – to normalne działanie launchera.

### Ze źródeł
Wymagania: JDK 21 lub nowszy, Maven. W katalogu projektu:

```
mvn javafx:run
```

---

## 2. Okno programu

| Obszar | Opis |
|---|---|
| **Pasek tytułu** | ikona, menu (File, Edit, Insert, View, Help), nazwa pliku z wersją programu, przyciski minimalizacji / maksymalizacji / zamknięcia. Kropka `•` przed nazwą oznacza niezapisane zmiany. Dwuklik na pasku maksymalizuje / przywraca okno, przeciąganie przesuwa okno (dociągnięcie do górnej krawędzi ekranu maksymalizuje), krawędzie okna służą do zmiany rozmiaru. Przy starcie okno dopasowuje się do ekranu (najwyżej 90 % jego powierzchni) albo wraca na miejsce i do rozmiaru z ostatniego uruchomienia. |
| **Pasek narzędzi** | Topic, Sub-Topic, Floating, Relationship, Summary, Boundary, Notes, Label, Link, Markers, Stickers, Illustration, Cofnij/Ponów, Zoom, Dopasuj (Fit map), wybór motywu (Theme). Domyślnie widać same ikony – nazwa przycisku pojawia się w podpowiedzi po najechaniu myszą. Przycisk z liniami na **prawym końcu paska** włącza / wyłącza opisy przycisków; ustawienie jest zapamiętywane między uruchomieniami. |
| **Płótno mapy** | obszar roboczy z mapą. |
| **Panel boczny** | nagłówek z nazwą zaznaczonego elementu i zakładki **Topic**, **Markers**, **Stickers**, **Illustrations**. |
| **Pasek stanu** | podpowiedzi i komunikaty (lewa strona), aktualne powiększenie (prawa strona). |

Nowa mapa zawiera temat centralny i cztery tematy główne. Przykładową, rozbudowaną mapę
otworzysz przez **Help → Open demo map**.

---

## 3. Tematy

### Rodzaje tematów
- **Central Topic** – temat centralny, korzeń mapy. Nie można go usunąć.
- **Main Topic** – tematy główne, rozmieszczane naprzemiennie po prawej i lewej stronie tematu
  centralnego. Każda gałąź dostaje własny kolor.
- **Sub-Topic** – podtematy dowolnego poziomu.
- **Floating Topic** – temat swobodny, niepołączony z drzewem; może mieć własne podtematy.
- **New topic here** (*Nowy temat tutaj*) – prawy przycisk na pustym tle: nowy, samodzielny temat w miejscu
  kliknięcia, wyglądający jak **temat główny (druga warstwa)** – z kolorem kolejnej gałęzi, bez przerywanej
  obwódki tematu swobodnego. Jest początkiem nowego drzewa: **Tab** dodaje do niego podtematy (w stylu
  podtematów), **Enter** – kolejny taki samodzielny temat pod spodem. Można go przeciągać, a przeciągnięty na
  inny temat zostaje do niego dołączony.

### Dodawanie
| Czynność | Sposób |
|---|---|
| Temat na tym samym poziomie (za zaznaczonym) | **Enter**, przycisk *Topic*, *Insert → Topic* |
| Temat na tym samym poziomie (przed zaznaczonym) | **Shift+Enter** |
| Podtemat | **Tab** lub **Insert**, przycisk *Sub-Topic* |
| Temat swobodny | dwuklik na pustym tle (w miejscu kliknięcia), przycisk *Floating*, menu kontekstowe tła *New floating topic* |
| Samodzielny temat w stylu tematu głównego | menu kontekstowe tła *New topic here* (w miejscu kliknięcia) |

Gdy zaznaczony jest temat centralny, *Topic* dodaje nowy temat główny.
Nowy temat od razu otwiera pole edycji tytułu.

### Edycja tytułu
- **F2**, dwuklik na temacie lub po prostu zacznij pisać, gdy temat jest zaznaczony.
- **Enter** lub **Tab** zatwierdza, **Esc** anuluje.
- Tytuł można też zmienić w panelu bocznym (zakładka *Topic → Title*).

### Przenoszenie
- Przeciągnij temat na inny temat – stanie się jego podtematem (cel jest podświetlany).
- Przeciągnij temat daleko na puste tło – zostanie odłączony jako temat swobodny.
  Krótkie, przypadkowe przeciągnięcie na tło nic nie zmienia (temat wraca na miejsce).
- Temat swobodny przeciągnięty na inny temat zostaje do niego dołączony.

### Usuwanie
**Delete** lub **Backspace** usuwa zaznaczone tematy wraz z podtematami.
Usuwane są też relacje, podsumowania i ramki, które ich dotyczyły.

### Kopiowanie, wycinanie i wklejanie
Cały temat razem ze wszystkimi podtematami można skopiować i wkleić w tej samej albo **w innej mapie**,
także otwartej w innym oknie BrainStorm.

- **Ctrl+C** (*Edit → Copy*, lub *Copy* w menu prawego przycisku) – kopiuje zaznaczone tematy z podtematami.
  Przy kilku zaznaczonych tematach kopiowany jest każdy z nich (temat leżący wewnątrz innej kopiowanej gałęzi
  nie jest dublowany).
- **Ctrl+X** (*Cut*) – to samo, a potem usuwa tematy z mapy (tematu centralnego nie da się wyciąć, można go skopiować).
- **Ctrl+V** lub **Shift+Insert** (*Paste*, *Paste as subtopic*) – wkleja jako podtematy zaznaczonego tematu
  (bez zaznaczenia – pod temat centralny). Wklejone tematy zostają zaznaczone.
- *Paste here* w menu prawego przycisku na **pustym tle** wkleja skopiowane gałęzie jako tematy swobodne w miejscu kliknięcia.

Razem z tematami kopiowane są: notatki z grafikami, etykiety, linki, markery, naklejki (także własne)
i ilustracje, a także relacje, ramki i podsumowania leżące **w całości** wewnątrz kopiowanych gałęzi
(relacja do tematu spoza kopii jest pomijana). Link do tematu wewnątrz kopii wskazuje po wklejeniu na jego
nową kopię. Tę samą gałąź można wkleić wiele razy; całe wklejenie cofa się jednym **Ctrl+Z**.

**Drugie okno**: *File → New window* (**Ctrl+Shift+W**) otwiera kolejne okno BrainStorm (lekko przesunięte),
w którym możesz otworzyć inną mapę i przenosić między nimi tematy przez Ctrl+C / Ctrl+V. Każde okno to
osobny program z własną historią cofania. Tematy trafiają do systemowego schowka, więc działa to też
z BrainStorm uruchomionym drugi raz w zwykły sposób.

**Inne programy**: skopiowane tematy są w schowku także jako zwykły tekst (konspekt z wcięciami tabulatorem),
więc można je wkleić np. do Notatnika lub e-maila. Działa to też w drugą stronę: tekst skopiowany z innego
programu wkleja się jako tematy – każda niepusta linia to temat, linia wcięta głębiej (tabulatorem lub
spacjami) jest podtematem poprzedniej, a punktory `-`, `*`, `•`, `1.` są pomijane.

> Skróty Ctrl+C / Ctrl+X / Ctrl+V działają na mapie. W polu tekstowym (edycja tytułu, panel boczny, notatki)
> kopiują i wklejają tekst, jak zwykle.

### Import innej mapy (projektu)
Do dowolnego tematu możesz dołączyć **inną mapę** (plik `.bstorm`) – np. mapę modułu do mapy całego projektu.

1. Zaznacz temat, pod którym ma się pojawić importowana mapa.
2. **Insert → Import map…** (*Wstaw → Importuj mapę…*, **Ctrl+Shift+P**) i wybierz plik.
3. Temat centralny importowanej mapy staje się podtematem zaznaczonego tematu, a pod nim pojawia się całe jej
   drzewo – z notatkami, etykietami, markerami, naklejkami, ilustracjami oraz relacjami, ramkami i podsumowaniami
   leżącymi wewnątrz. Temat importu ma ikonę ⤓ (podpowiedź pokazuje ścieżkę pliku).

**Aktualizacja**: przy każdym otwarciu mapy głównej importy są wczytywane ponownie z ich plików. Jeśli
importowana mapa się zmieniła, zobaczysz jej nową wersję (pasek stanu: „Zaktualizowano z plików: …”).
Ręcznie: prawy przycisk na temacie importu → **Reload the imported map**. Importy zagnieżdżone (importowana
mapa sama importuje inne) też są aktualizowane; mapa nie może zaimportować samej siebie (także pośrednio).

**Tylko do odczytu**: zaimportowanych tematów nie można zmieniać – tytułu, notatek, etykiet, linku, markerów,
naklejek, obrazów, nie można dodawać do nich podtematów, usuwać ich, przeciągać, wycinać ani wklejać do nich.
Panel boczny pokazuje wtedy informację „tylko do odczytu”, a okno notatek otwiera się tylko do czytania.
Aby coś zmienić, użyj **Open the imported map** (prawy przycisk) – importowana mapa otworzy się w nowym oknie;
po zapisaniu jej zmiany pojawią się w mapie głównej przy następnym otwarciu (lub po *Reload the imported map*).

Co **można** zrobić z importem: przenieść go jako całość (przeciągając temat importu), usunąć go
(**Remove the import** / Delete na temacie importu), dodać obok niego temat, ramkę czy podsumowanie, narysować
relację do zaimportowanego tematu, skopiować zaimportowane tematy (**Ctrl+C**) – kopia wklejona gdzie indziej
jest już zwykłą, edytowalną kopią.

**Brakujący plik**: jeśli przy otwieraniu mapy nie da się znaleźć importowanego pliku, pojawia się okno
*Imported map not found* z **nazwą pliku i folderem**, z którego był wczytywany, oraz przyciskiem
**Find the file…** (*Wskaż plik…*) – wybierasz plik na dysku i import zostaje połączony na nowo (zapisz mapę,
aby zachować nowe położenie). *Not now* zostawia ostatnio wczytaną treść; temat importu ma wtedy czerwony znak
ostrzegawczy, a w menu prawego przycisku jest **Find the imported file…**. Ścieżka pliku zmienia się też przez
**Change the imported file…**.

Mapa zapamiętuje ścieżkę importu bezwzględną i względną (względem swojego folderu), więc gdy przeniesiesz
cały folder z mapami w inne miejsce, importy zostaną znalezione bez pytania. Ostatnio wczytana treść importu
jest też zapisana w pliku mapy głównej, więc mapa otworzy się nawet bez importowanych plików.

---

## 4. Zaznaczanie i nawigacja

- **Klik** – zaznacza temat (lub relację, ramkę, podsumowanie).
- **Ctrl+klik** – dodaje / usuwa temat z zaznaczenia (potrzebne np. do Summary i Boundary dla kilku tematów).
- **Klik w puste tło** lub **Esc** – czyści zaznaczenie.
- **Strzałki** – przechodzenie między tematami (rodzic, dzieci, rodzeństwo).

---

## 5. Elementy tematu: Notes, Label, Link

Wszystkie edytujesz w panelu bocznym, zakładka **Topic**.

### Notes – notatki
- **Ctrl+Shift+N**, przycisk *Notes*, menu kontekstowe *Notes…* albo **kliknięcie ikony notatki** na temacie
  otwiera notatkę w **osobnym oknie**.
- W oknie wpisujesz tekst i dodajesz **grafiki**:
  - *Add picture…* – wybór plików (PNG, JPG, GIF, BMP, TIFF),
  - *Paste picture* lub **Ctrl+V** – obraz skopiowany do schowka (np. zrzut ekranu),
  - przeciągnięcie plików obrazów z Eksploratora na okno.
  Grafiki są zmniejszane do 1200 px na dłuższym boku. Kliknięcie miniatury pokazuje obraz w pełnym rozmiarze,
  `✕` usuwa go z notatki.
- **Save** (Ctrl+S / Ctrl+Enter) lub zamknięcie okna zapisuje notatkę, **Cancel** porzuca zmiany
  (Esc zamyka okno, jeśli nic nie zmieniono).
- Tekst notatki można też edytować w panelu bocznym; przycisk *Open in window…* otwiera okno notatki.
- Temat z notatką ma ikonę notatki; podpowiedź pokazuje początek tekstu i liczbę grafik.

### Label – etykiety
- **Ctrl+L**, przycisk *Label* lub menu kontekstowe *Labels…* otwiera pole edycji pod zaznaczonym tematem.
- Wpisz etykiety rozdzielone przecinkami i naciśnij **Enter** (Esc anuluje). Usunięcie tekstu usuwa etykiety.
- Etykiety wyświetlane są **na dolnej krawędzi tematu**, w kolorze jego gałęzi.
  **Dwuklik** na etykietach otwiera ich edycję.
- W panelu bocznym (sekcja *Labels*) można też dodawać etykiety i usuwać je krzyżykiem `✕`.
- **Podpowiedzi:** podczas pisania (na mapie i w panelu) pod polem pojawia się lista etykiet już użytych
  w mapie – najczęściej używane na górze, najpierw pasujące początkiem, potem zawierające wpisany tekst.
  Etykiety już wpisane w polu nie są podpowiadane.
  - **↓ / ↑** – wybór podpowiedzi, **Enter** lub **Tab** – wstawienie (Tab bierze pierwszą),
  - **Esc** – zamknięcie listy, kliknięcie – wstawienie,
  - **Ctrl+Spacja** lub **↓** przy zamkniętej liście – pokazanie podpowiedzi.
  Enter bez wybranej podpowiedzi zatwierdza etykiety.

### Link – odnośnik
- **Ctrl+K**, przycisk *Link*.
- Możliwości:
  - adres www (np. `example.com` – brakujące `https://` zostanie dodane), przycisk **Set**,
  - plik na dysku – przycisk **File…**,
  - inny temat tej samej mapy – przycisk **Topic…**.
- Temat z linkiem ma ikonę łącza – kliknięcie otwiera stronę / plik albo przechodzi do wskazanego tematu.
- **Open** otwiera link, **✕** go usuwa.

---

## 6. Markers

Markery to małe ikony przed tytułem tematu.

- **Ctrl+Shift+M**, przycisk *Markers* lub zakładka **Markers** w panelu bocznym.
- Kliknięcie markera dodaje go do zaznaczonych tematów; ponowne kliknięcie usuwa.
- Z każdej kategorii temat może mieć jeden marker – wybranie innego z tej samej kategorii zastępuje poprzedni.
- **Remove all markers** usuwa wszystkie markery.
- Kliknięcie markera na mapie otwiera menu: zamiana na inny z tej samej kategorii lub *Remove marker*.

| Kategoria | Markery |
|---|---|
| Priority | priorytet 1–6 |
| Task progress | 0%, 25%, 50%, 75%, 100% |
| Flag | flagi: czerwona, pomarańczowa, żółta, zielona, niebieska, fioletowa |
| Star | gwiazdki w tych samych kolorach |
| Symbol | ✓, ✗, ?, !, i, serce |

---

## 7. Stickers

Naklejki to kolorowe obrazki wyświetlane nad tytułem tematu.

- **Ctrl+Shift+T**, przycisk *Stickers* lub zakładka **Stickers**.
- Kliknij naklejkę, aby umieścić ją na zaznaczonych tematach (lub zaznaczonej ramce).
- **Wyszukiwanie**: pole *Search stickers by name…* (*Szukaj naklejki po nazwie…*) nad naklejkami pokazuje
  tylko pasujące – po nazwie polskiej lub angielskiej albo po temacie (np. „zwierzęta” pokaże wszystkie
  zwierzęta). Wielkość liter i polskie znaki nie mają znaczenia („zolw” znajdzie żółwia); kilka słów zawęża
  wynik. Obejmuje też Twoje własne naklejki. **Esc** czyści wyszukiwanie.
- Naklejki są podzielone na tematy (nazwa naklejki pojawia się po najechaniu myszą):

| Temat | Naklejki |
|---|---|
| Space (Kosmos) | rakieta, planeta z pierścieniem, Ziemia, Księżyc, Słońce, gwiazda, kometa, galaktyka, UFO, astronauta, satelita, czarna dziura, gwiazdozbiór, kosmita |
| Emotions (Emocje) | uśmiech, śmiech, mrugnięcie, zakochany, na luzie, zdziwiony, smutny, zły, zamyślony, śpiący, impreza |
| Animals (Zwierzęta) | kot, pies, lis, sowa, ryba, ptak, miś, królik, pszczoła, żółw |
| Plants (Rośliny) | drzewo, świerk, kwiat, tulipan, kaktus, liść, grzyb, słonecznik, palma, czterolistna koniczyna |
| Buildings (Budynki) | dom, wieżowce, zamek, fabryka, latarnia morska, namiot, sklep, szkoła |
| Vehicles (Pojazdy) | samochód, autobus, rower, pociąg, samolot, żaglówka, ciężarówka, balon |
| Objects (Przedmioty) | pomysł (żarówka), cel, puchar, prezent, klucz, kłódka, zegar, kalendarz, książka, ołówek, pieniądze, wykres, szukaj (lupa), rozmowa, puzzle |
| Weather (Pogoda) | chmura, słońce i chmura, deszcz, burza, płatek śniegu, tęcza, parasol |

- Temat może mieć jeden obrazek: naklejka zastępuje ilustrację i odwrotnie.
- **Remove sticker / image** (zakładka *Stickers*) lub **Remove image** (zakładka *Topic*) usuwa naklejkę.

### Styl naklejek: kolorowe lub szkic
Lista **Style** (*Styl*) na górze zakładki *Stickers* określa, jak rysowane są naklejki **tej mapy**:
- **As the theme says** (*Zgodnie z motywem*, domyślnie) – w motywie *Pencil* (*Ołówek*) naklejki są szkicem,
  w pozostałych motywach są kolorowe;
- **Colour** (*Kolorowe*) – zawsze kolorowe obrazki;
- **Sketch (pencil)** (*Szkic (ołówek)*) – zawsze szkic ołówkiem: kontur i granice kolorów rysowane kreską,
  ciemniejsze miejsca zakreskowane (najciemniejsze – kreskowaniem krzyżowym). Na jasnym tle kreska jest
  grafitowa, na ciemnym (np. *Space*) – jasna jak kreda.

Dotyczy to wszystkich naklejek, także Twoich własnych, na tematach i ramkach. Ustawienie zapisuje się w mapie
i można je cofnąć (Ctrl+Z). Eksport do XMind zawsze zapisuje naklejki kolorowe.

### Własne naklejki
W zakładce *Stickers*, pod kosmicznymi naklejkami, jest sekcja **My stickers** (*Moje naklejki*).
- **Add stickers…** (*Dodaj naklejki…*) dodaje obrazy z plików (PNG, JPG, GIF, BMP, TIFF, można wybrać kilka
  naraz); pliki obrazów możesz też po prostu upuścić na zakładkę.
- Obraz jest zmniejszany do **128 px** na dłuższym boku (proporcje zachowane) i zapisywany w
  `~/.brainstorm/stickers`, więc Twoje naklejki są dostępne we wszystkich mapach. Najlepiej wyglądają
  obrazy PNG z przezroczystym tłem.
- Kliknij naklejkę, aby umieścić ją na zaznaczonych tematach lub ramce – tak jak kosmiczną.
- Prawy przycisk na naklejce: **Rename…** (nazwa widoczna w podpowiedzi i w panelu *Topic*) oraz
  **Delete from list** (usuwa ją z listy; tematy, które już jej używają, zachowują naklejkę).
- Użyte naklejki są zapisywane w pliku mapy (`.bstorm`), więc mapa wygląda tak samo na innym komputerze;
  po otwarciu takiej mapy jej naklejki trafiają do Twojej listy. Eksport do XMind zapisuje je jako obrazy,
  a ponowny import z XMind przywraca je jako naklejki.

---

## 8. Illustrations

Ilustracje to Twoje własne obrazki dołączane do tematów.

### Import
- **Ctrl+Shift+I**, przycisk *Illustration*, albo zakładka **Illustrations → Import images…**.
- Obsługiwane formaty: PNG, JPG, GIF, BMP, TIFF.
- Każdy obraz jest **zmniejszany do 50 px na dłuższym boku** (proporcje zachowane) i zapisywany
  jako PNG. Mniejsze obrazy nie są powiększane.
- Jeśli zaznaczony jest temat lub ramka, ostatni zaimportowany obraz zostaje od razu do nich dodany.
- Pliki obrazów można też **przeciągnąć z Eksploratora** prosto na mapę.

### Lista ilustracji
- Zaimportowane obrazy trafiają na stałą listę (zakładka **Illustrations**), dostępną we wszystkich mapach.
- **Dwuklik** na pozycji lub **Add to topic** – dodaje ilustrację do zaznaczonego tematu / ramki.
- **Rename** – zmiana nazwy, **Delete** – usunięcie z listy (mapy, które jej używają, zachowują swoją kopię).
- Lista przechowywana jest w katalogu `%USERPROFILE%\.brainstorm\illustrations`.

Ilustracje są zapisywane wewnątrz pliku mapy, więc mapa otwarta na innym komputerze wygląda tak samo.

---

## 9. Relationship

Relacja to strzałka (domyślnie przerywana) łącząca dowolne dwa elementy: tematy z różnych gałęzi, tematy
swobodne, a także ramki **Boundary**.

### Tworzenie
- Zaznacz **dwa tematy** (Ctrl+klik) i naciśnij **Ctrl+Shift+R** (lub przycisk *Relationship*), albo
- zaznacz **jeden temat lub ramkę**, naciśnij **Ctrl+Shift+R**, a następnie kliknij temat lub ramkę docelową.
  Do momentu kliknięcia za kursorem rysowana jest linia podglądu; **Esc** lub klik w tło anuluje.
- Z ramki można też wybrać *Relationship from here* w menu kontekstowym.

### Opis
- Po utworzeniu relacji od razu otwiera się pole opisu (**Enter** zatwierdza, **Esc** pomija).
- Później: **dwuklik** na strzałce lub *Edit label* w menu kontekstowym.
- Opis wyświetla się w środku krzywej; dłuższy tekst zawija się do kilku linii.

### Kształt krzywej
- Kliknij strzałkę, aby ją zaznaczyć – pojawią się **dwa uchwyty (wektory)**: jeden przy początku,
  drugi przy końcu strzałki, połączone z nimi cienką linią.
- Przeciągnij uchwyt, aby zmienić kierunek i siłę wygięcia przy danym końcu – można uzyskać łuki,
  kształt litery S, pętle omijające inne tematy.
- Wektory są zapisywane względem tematów, więc po przesunięciu tematu kształt jest zachowany.
- Menu kontekstowe: **Reverse direction** (odwraca kierunek strzałki), **Reset curve** (przywraca
  automatyczny łuk), **Delete**.

### Wygląd: kolor, przezroczystość, styl
Po zaznaczeniu relacji panel boczny (zakładka *Topic*) pokazuje jej ustawienia:
- **Color** – *Auto* (kolor motywu), jedna z 10 próbek albo dowolny kolor w polu *Custom*.
- **Opacity** – suwak 10–100 %. Opis relacji pozostaje czytelny (nie spada poniżej 55 %).
  Całe przeciągnięcie suwaka to jeden krok cofania.
- **Line style** – ciągła, przerywana (domyślna), kropkowana, kreska-kropka.
- **Width** – cienka, normalna, średnia, gruba.
- **Arrows** – grot na końcu (domyślnie), na obu końcach, tylko na początku albo bez grotów.
- **Reset style** – przywraca wygląd domyślny.

To samo jest w menu prawego przycisku na relacji: *Color*, *Opacity*, *Line style* (z grubością), *Arrows*,
*Reset style*. Zaznaczona relacja zachowuje swój kolor – wyróżnia ją poświata pod linią.
Wygląd zapisuje się w pliku `.bstorm` i w eksporcie XMind (kolor, wzór i grubość linii, groty;
przezroczystości XMind nie obsługuje – BrainStorm odczytuje ją z własnego pliku `.xmind`).

---

## 10. Summary

Podsumowanie to klamra obejmująca kilka sąsiednich tematów z jednego poziomu i dodatkowy temat podsumowujący.

1. Zaznacz jeden lub kilka tematów-rodzeństwa (Ctrl+klik). Muszą mieć wspólnego rodzica.
2. Naciśnij **Ctrl+]** lub przycisk *Summary*.
3. Wpisz tytuł tematu podsumowującego.

Temat podsumowujący można edytować jak zwykły temat (tytuł, notatki, markery…).
Menu kontekstowe klamry: *Edit summary*, *Delete summary*.

---

## 11. Boundary

Ramka (Boundary) obejmuje temat lub kilka sąsiednich tematów-rodzeństwa wraz z ich podtematami.

### Tworzenie
1. Zaznacz temat albo kilka tematów-rodzeństwa (Ctrl+klik). Temat swobodny może być objęty ramką tylko pojedynczo.
2. Naciśnij **Ctrl+B** lub przycisk *Boundary*.
3. Od razu otwiera się pole opisu – wpisz go i naciśnij **Enter** (albo **Esc**, aby pominąć).

### Opis ramki
- Opis wyświetla się w **lewym górnym rogu** ramki; etykieta przesłania linię ramki w połowie wysokości tekstu.
- Edycja: **dwuklik** na ramce lub *Edit description* w menu kontekstowym.

### Markers, Stickers, Illustrations na ramce
- Zaznacz ramkę (klik na jej krawędzi / tle albo na etykiecie). Panel boczny pokaże „Boundary: <opis>”.
- Użyj zakładek **Markers**, **Stickers**, **Illustrations** (lub przycisków na pasku narzędzi) tak
  samo jak dla tematu. Elementy pojawią się w etykiecie: obrazek, markery, opis.
- Menu kontekstowe ramki: *Markers…*, *Sticker…*, *Illustration…*, *Clear markers*, *Remove image*,
  *Relationship from here*, *Delete boundary*.

### Relacje
Ramka może być początkiem lub końcem relacji (zob. [Relationship](#9-relationship)).
Usunięcie ramki usuwa także jej relacje.

---

## 12. Widok i motywy

| Czynność | Sposób |
|---|---|
| Przesuwanie mapy | przeciąganie pustego tła, kółko myszy, środkowy przycisk myszy |
| Powiększenie | **Ctrl+kółko** (względem kursora), **Ctrl+=** / **Ctrl+-** |
| Rzeczywisty rozmiar | **Ctrl+0** |
| Dopasuj całą mapę | **Ctrl+9**, przycisk *Fit map* |
| Wyśrodkuj temat centralny | **Ctrl+H** |

### Motywy
Wybór: lista **Theme** na pasku narzędzi lub **View → Theme**. Motyw jest zapisywany razem z mapą.

- **Space** – ciemne, gwiaździste tło z mgławicami, świecące, kolorowe gałęzie, zaokrąglone tematy.
- **Blue** – płaskie, granatowo-morskie tło, temat centralny z cyjanową obwódką, niebieskie tematy
  główne, ciemnoniebieskie podtematy połączone łamanymi liniami, niebieskie relacje.
- **Pencil** (*Ołówek*) – szkic ołówkiem na papierze: kremowe tło z delikatnym ziarnem, obrysy tematów
  i połączenia rysowane „odręcznie” podwójną, lekko drżącą grafitową kreską (końce kreski lekko zachodzą
  na siebie), pismo odręczne (czcionka *Segoe Print*). **Każdy kolejny poziom ma cieńszą linię**: temat
  centralny najgrubszą, tematy główne cieńszą, podtematy jeszcze cieńszą itd. – tak samo połączenia
  prowadzące do tematów danego poziomu. Kształt kreski jest stały dla danego tematu (nie zmienia się przy
  odświeżaniu). Działa też z *Topic colors* (obrysy w kolorach warstw) i z własnym tłem mapy.

W polskiej wersji nazwy motywów to *Kosmos*, *Niebieski* i *Ołówek*.

### Jasny interfejs
**View → Light interface** (*Widok → Jasny interfejs*) przełącza kolory samej aplikacji – paska tytułu, menu,
paska narzędzi, panelu bocznego, okien dialogowych i okna notatek – na jasne, ciepłe „papierowe” (zaznaczone)
lub z powrotem na ciemne. Mapa zachowuje swój motyw. Ustawienie jest zapamiętywane dla następnych uruchomień.

Przy **zmianie motywu** program pyta, czy dopasować kolory aplikacji: po wybraniu *Pencil* proponuje jasny
interfejs (*Switch to light* / *Keep dark*), a po powrocie do *Space* lub *Blue* z jasnym interfejsem – ciemny
(*Switch to dark* / *Keep light*). Zaznacz **Don't ask again** (*Nie pytaj ponownie*), aby program więcej nie
pytał; przełącznik w menu *View* działa dalej. Otwarcie mapy z innym motywem niczego nie zmienia ani nie pyta.

### Język interfejsu
**View → Language** (po polsku: **Widok → Język**) – *English* lub *Polski*. Zmiana działa od razu:
menu, pasek narzędzi, panel boczny, okna i podpowiedzi przechodzą na wybrany język; otwarta mapa
i historia cofania zostają bez zmian. Wybór jest zapamiętywany (`~/.brainstorm/settings.properties`);
przy pierwszym uruchomieniu program wybiera polski, jeśli system Windows jest po polsku, w innym
wypadku angielski.

Tytuły tematów to treść mapy, więc zmiana języka ich nie tłumaczy; nowa mapa (*File → New*) dostaje
tytuły w bieżącym języku („Temat centralny”, „Temat główny 1”…).

> Ta instrukcja podaje nazwy poleceń po angielsku (jak w wersji angielskiej), np. *Insert → Boundary*.
> W wersji polskiej są to odpowiednio: *File* = *Plik*, *Edit* = *Edycja*, *Insert* = *Wstaw*,
> *View* = *Widok*, *Help* = *Pomoc*; *Topic* = *Temat*, *Sub-Topic* = *Podtemat*, *Relationship* = *Relacja*,
> *Summary* = *Podsumowanie*, *Boundary* = *Ramka*, *Notes* = *Notatki*, *Labels* = *Etykiety*,
> *Markers* = *Markery*, *Stickers* = *Naklejki*, *Illustrations* = *Ilustracje*.

### Tło mapy
**View → Background…** (**Ctrl+Shift+B**) lub *Background…* w menu prawego przycisku na pustym tle.
Każda zmiana w oknie jest od razu widoczna na mapie; **Apply** zapisuje tło (jeden krok cofania),
**Cancel** lub ✕ przywraca poprzedni wygląd.

- **Theme** – tło motywu (gwiaździste niebo w *Space*, jednolity kolor w *Blue*).
- **Solid color** – jeden kolor: kliknij próbkę z **palety** (20 kolorów: ciemne, akcentowe i jasne)
  albo wybierz dowolny kolor w polu **Custom**.
- **Gradient** – przejście między dwoma kolorami:
  - przyciski **From** / **To** wybierają, który koniec gradientu ustawiasz; kolor bierzesz z palety
    lub z pola *Custom*, **⇄** zamienia kolory miejscami,
  - **Presets** – gotowe gradienty (Nebula, Ocean, Aurora, Dusk, Sunset, Steel, Sky, Paper),
  - **Angle of the axis** – kąt pochylenia osi gradientu: 0° = od lewej do prawej, 90° = z góry na dół,
    180° = od prawej do lewej itd. Ustawiasz go suwakiem, wpisując wartość w stopniach albo przeciągając
    **pokrętło** (z **Shift** co 15°),
  - **Offset** – przesunięcie miejsca, w którym kolory się spotykają, wzdłuż osi (−100…+100 %):
    wartości ujemne dają więcej koloru *To*, dodatnie więcej koloru *From*; przycisk **0** wraca na środek.
  Podgląd w oknie pokazuje oś gradientu (linia przerywana) i punkt spotkania kolorów (kropka).
- **Stars over the background** – gwiazdy motywu *Space* rysowane na kolorze lub gradiencie.

Tło zapisuje się w pliku `.bstorm`, trafia do eksportu PNG, a w eksporcie XMind XMind pokazuje jeden kolor
(przy gradiencie: kolor pośredni) – BrainStorm odczytuje z własnego pliku `.xmind` pełne ustawienia.
Zmiana motywu nie zmienia własnego tła; aby wrócić do tła motywu, wybierz **Theme**.

### Kolory tematów według warstw
**View → Topic colors…** (**Ctrl+Shift+C**) lub *Topic colors…* w menu prawego przycisku na pustym tle.
Warstwa (poziom) to głębokość tematu w drzewie: **warstwa 1** – temat centralny (i tematy swobodne; tematy dodane przez *New topic here* są w warstwie 2),
**warstwa 2** – tematy główne, **warstwa 3** – podtematy itd. Kolor warstwy dostaje wypełnienie i ramka
tematu oraz linia, która do niego prowadzi.

- **By branch** – domyślnie: każda gałąź (temat główny z podtematami) ma jeden kolor motywu.
- **By level** – każda warstwa ma własny kolor: kliknij warstwę na liście, potem kolor z palety
  lub z pola *Custom*. Lista ma co najmniej 6 warstw (albo tyle, ile ma mapa); warstwy, których mapa
  jeszcze nie ma, są oznaczone *(no topics yet)*. Głębsze warstwy dodane później dostają kolor ostatniej.
  **Theme colors** wypełnia listę kolorami motywu.
- **Gradient** – kolory warstw są wybierane **skokowo z gradientu** między kolorami **From** i **To**
  (paleta, *Custom*, **⇄** zamiana, gotowe *Presets*):
  - zakres gradientu jest dzielony na **6 kolorów**: warstwa 1 dostaje kolor 1 (*From*), warstwa 2 – kolor 2
    … warstwa 6 – kolor 6 (*To*),
  - gdy mapa ma **więcej niż 6 warstw**, zakres jest dzielony na **tyle kolorów, ile jest warstw**,
    i kolory są przeliczane dla wszystkich warstw – ostatnia warstwa zawsze dostaje kolor *To*,
  - pasek pod przyciskami *From* / *To* pokazuje kolejne kroki z numerami, a lista warstw –
    kolor każdej warstwy.

Zmiany są od razu widoczne na mapie; **Apply** zapisuje (jeden krok cofania), **Cancel** przywraca poprzedni wygląd.
Ustawienie zapisuje się w pliku `.bstorm`; w eksporcie XMind każdy temat dostaje swój kolor, a BrainStorm
odczytuje z własnego pliku `.xmind` pełne ustawienia.

---

## 13. Pliki: zapis, PNG, XMind

| Czynność | Skrót | Uwagi |
|---|---|---|
| Nowa mapa | **Ctrl+N** | |
| Otwórz | **Ctrl+O** | pliki `.bstorm` |
| Zapisz | **Ctrl+S** | |
| Zapisz jako | **Ctrl+Shift+S** | |
| Eksport PNG | **Ctrl+E** | obraz całej mapy (dłuższy bok do 7600 px), z tłem mapy |
| Import z XMind | **Ctrl+Shift+O** | pliki `.xmind` |
| Eksport do XMind | **Ctrl+Shift+E** | |
| Zamknij | **Alt+F4** | |

Przy zamykaniu programu, otwieraniu innej mapy lub tworzeniu nowej program pyta o zapisanie niezapisanych zmian.

### Format `.bstorm`
Własny format programu (JSON). Zachowuje wszystko: tematy, notatki (z grafikami), etykiety, linki, markery,
naklejki, ilustracje (osadzone w pliku), relacje z opisami i kształtem krzywej, ramki z opisami
i dekoracjami, podsumowania, pozycje tematów swobodnych i motyw.

### XMind
- **Import** obsługuje nowy format XMind (`content.json`, XMind Zen / 2020+) oraz XMind 8 (`content.xml`).
  Wczytywany jest pierwszy arkusz. Markery XMind są zamieniane na najbliższe odpowiedniki.
- **Eksport** tworzy plik `.xmind` otwierany w XMind wraz z motywem kolorów, obrazkami, grafikami w notatkach, relacjami
  (z opisem i kształtem krzywej), ramkami i podsumowaniami.
- Ograniczenia: markery, naklejki i ilustracje na **ramkach** nie są przenoszone do XMind
  (zostaje opis ramki) – pozostają tylko w `.bstorm`.

---

## 14. Cofanie zmian

- **Ctrl+Z** – cofnij, **Ctrl+Y** – ponów (także przyciski na pasku narzędzi).
- Cofać można każdą zmianę mapy: dodawanie i usuwanie elementów, edycję tekstów, przenoszenie,
  zmianę kształtu relacji, dekoracje, zmianę motywu.

---

## 15. Menu kontekstowe

Prawy przycisk myszy otwiera menu zależne od miejsca kliknięcia:

| Miejsce | Pozycje |
|---|---|
| Puste tło | New topic here, New floating topic, Paste here, Fit map, Center central topic, Background…, Topic colors… |
| Temat | Topic (sibling) / Add main topic, Sub-Topic, Copy, Cut, Paste as subtopic, Edit title, Notes…, Labels…, Link…, Open link, Markers…, Sticker…, Illustration…, Remove image, Relationship, Boundary, Summary, Delete |
| Relacja | Edit label, Reverse direction, Reset curve, Color, Opacity, Line style, Arrows, Reset style, Delete |
| Ramka | Edit description, Relationship from here, Markers…, Sticker…, Illustration…, Clear markers, Remove image, Delete boundary |
| Podsumowanie | Edit summary, Delete summary |
| Zaimportowany temat | Imported from … (informacja), Find the imported file…, Open the imported map, Reload the imported map, Change the imported file…, Topic (sibling), Copy, Cut, Notes…, Relationship, Boundary, Summary, Remove the import |
| Marker na temacie (lewy klik) | zamiana na inny marker z kategorii, Remove marker |

---

## 16. Skróty klawiszowe

| Skrót | Działanie |
|---|---|
| Enter / Shift+Enter | nowy temat za / przed zaznaczonym |
| Tab, Insert | podtemat |
| F2, pisanie | edycja tytułu |
| Delete, Backspace | usuń zaznaczenie |
| Strzałki | nawigacja |
| Esc | anuluj / wyczyść zaznaczenie |
| Ctrl+klik | zaznaczenie wielu tematów |
| Ctrl+Shift+R | Relationship |
| Ctrl+] | Summary |
| Ctrl+B | Boundary |
| Ctrl+Shift+B | tło mapy (kolor / gradient) |
| Ctrl+Shift+C | kolory tematów według warstw (kolory / gradient) |
| Ctrl+Shift+N | okno notatek (tekst i grafiki) |
| Ctrl+L | edycja etykiet zaznaczonego tematu |
| Ctrl+K | Link |
| Ctrl+Shift+M | Markers |
| Ctrl+Shift+T | Stickers |
| Ctrl+Shift+I | Illustration (import) |
| Ctrl+Z / Ctrl+Y | cofnij / ponów |
| Ctrl+C / Ctrl+X / Ctrl+V | kopiuj / wytnij / wklej temat z podtematami (także między oknami i mapami) |
| Shift+Insert | wklej |
| Ctrl+Shift+W | nowe okno BrainStorm |
| Ctrl+Shift+P | importuj inną mapę do zaznaczonego tematu |
| Ctrl+= / Ctrl+- / Ctrl+0 | powiększ / pomniejsz / 100% |
| Ctrl+9 | dopasuj mapę |
| Ctrl+H | wyśrodkuj temat centralny |
| Ctrl+N / Ctrl+O / Ctrl+S / Ctrl+Shift+S | nowa / otwórz / zapisz / zapisz jako |
| Ctrl+E | eksport PNG |
| Ctrl+Shift+O / Ctrl+Shift+E | import / eksport XMind |
| Alt+F4 | zamknij program |

Lista skrótów jest też dostępna w programie: **Help → Keyboard shortcuts**.

---

## 17. Dla programisty: budowanie i wydania

### Struktura projektu
| Ścieżka | Zawartość |
|---|---|
| `src/main/java/com/timeron/brainstorm/model` | model mapy (Topic, Relationship, Boundary, Summary, MindMap…) |
| `src/main/java/com/timeron/brainstorm/io` | zapis `.bstorm`, format XMind, biblioteka ilustracji, obróbka obrazów |
| `src/main/java/com/timeron/brainstorm/ui` | płótno mapy, panel boczny, motywy, markery, naklejki, pasek tytułu |
| `src/main/resources/com/timeron/brainstorm` | style CSS motywów, ikona, `version.properties` |
| `appupdater/` | ikony (`brainstorm.ico` dla .exe, `icon.png` dla AppUpdatera, `brainstorm.png`), krótka instrukcja `instrukcja.md`, `RELEASE_NOTES.md` |
| `scripts/` | `deploy.py` / `deploy.bat`, `make_icon.py` |

### Uruchomienie deweloperskie
```
mvn javafx:run
```

### Wersja
Wersja programu (`MAJOR.MINOR.PATCH`) jest zapisana w `pom.xml` (`<version>`). Program odczytuje ją
w czasie budowania i pokazuje w tytule okna oraz w *Help → About*.

### Wydanie (deploy)
```
python scripts\deploy.py            podbija PATCH (1.0.2 -> 1.0.3) i buduje paczkę
python scripts\deploy.py --minor    1.0.7 -> 1.1.0
python scripts\deploy.py --major    1.4.2 -> 2.0.0
python scripts\deploy.py --no-bump  przebudowa bieżącej wersji
python scripts\deploy.py --offline  Maven bez dostępu do internetu
```
lub dwuklik na `scripts\deploy.bat`.

Skrypt:
1. podbija wersję w `pom.xml`,
2. zamienia sekcję **[Unreleased]** w `appupdater/RELEASE_NOTES.md` na `[wersja] – data`,
3. buduje aplikację Mavenem (w osobnym katalogu `target/deploy`, nie przeszkadza uruchomionej wersji deweloperskiej),
4. tworzy przez `jpackage` katalog z `BrainStorm.exe` i wbudowaną Javą (bez instalatora),
5. dołącza tę instrukcję (`INSTRUKCJA_SZCZEGOLOWA.md`) i `RELEASE_NOTES.md`,
6. dodaje pliki dla **AppUpdatera**: `appupdater.properties` (name, version, exe, icon, manual, preserve),
   `appupdater/icon.png` (ikona na liście) i `appupdater/instrukcja.md` (instrukcja wyświetlana w AppUpdaterze),
7. pakuje całość do `C:\__Programowanie\__Projekty\__Releases\BrainStorm-<wersja>.zip`, a obok zapisuje
   `BrainStorm-<wersja>.txt` z opisem zmian tej wersji (pokazywany przez AppUpdater).

W razie błędu wersja i notatki wydania są przywracane.

### Release notes
Każdą zmianę dopisuj w `appupdater/RELEASE_NOTES.md` w sekcji **[Unreleased]**
(podsekcje: *Nowe*, *Zmiany*, *Poprawki*, *Uwagi*). Numer wersji i datę wstawia skrypt deploy.

### Ikona
`python scripts\make_icon.py` generuje ikonę od nowa (`appupdater/brainstorm.ico`, `brainstorm.png`, `icon.png`
oraz ikonę okna w zasobach). Wymaga biblioteki Pillow.

---

## 18. Rozwiązywanie problemów

| Problem | Rozwiązanie |
|---|---|
| Program antywirusowy (np. AVG) zgłasza `BrainStorm.exe` | Plik nie jest podpisany cyfrowo, co bywa przyczyną fałszywych alarmów. Zgłoś plik do producenta antywirusa jako fałszywy alarm albo dodaj wyjątek. |
| Nie mogę dodać podsumowania / ramki dla kilku tematów | Tematy muszą być rodzeństwem (wspólny rodzic). Temat centralny nie może być objęty. |
| Temat odłączył się od drzewa | Został przeciągnięty daleko na tło. Przeciągnij go z powrotem na temat-rodzica albo cofnij (**Ctrl+Z**). |
| Nie widzę mapy | **Ctrl+9** dopasowuje widok do całej mapy, **Ctrl+H** wyśrodkowuje temat centralny. |
| Po imporcie z XMind brakuje arkuszy | Importowany jest tylko pierwszy arkusz pliku XMind. |
