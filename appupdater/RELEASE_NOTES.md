# BrainStorm – Release Notes

Zmiany przygotowane do kolejnego wydania wpisuj w sekcji **[Unreleased]**.
Skrypt `scripts/deploy.py` przy budowaniu paczki zamienia ją na sekcję z numerem wersji i datą
i dołącza ten plik do archiwum zip.

## [Unreleased]

## [1.0.9] – 2027-01-02

### Poprawki
- **Historia cofania zużywa dużo mniej pamięci** – obrazy (ilustracje, obrazki w notatkach, własne naklejki)
  są przechowywane w historii tylko raz, a nie w każdym z 200 kroków. Przy mapie z 30 obrazkami (3,5 MB)
  historia zajmuje ok. 9 MB zamiast ok. 1,4 GB. Dodatkowo historia ma limit rozmiaru (ok. 50 MB), po którego
  przekroczeniu najstarsze kroki są usuwane.
- Upuszczenie przeciąganego tematu na jego własny temat nadrzędny niczego nie zmienia – wcześniej temat
  przeskakiwał na koniec listy podtematów, a mapa była oznaczana jako zmieniona.

## [1.0.8] – 2027-01-01

### Nowe
- **Motyw „Pencil” (Ołówek)** – mapa jak szkic ołówkiem: papierowe tło z ziarnem, obrysy tematów i połączenia
  rysowane odręcznie podwójną grafitową kreską, pismo odręczne. Każdy kolejny poziom tematów ma cieńszą linię.
  Motyw przechodzi też przez eksport / import XMind.
- **Szkicowane naklejki** – w zakładce *Stickers* lista *Style*: *As the theme says* (domyślnie: szkic ołówkiem
  w motywie Pencil, kolor w pozostałych), *Colour* albo *Sketch (pencil)*. Szkic obejmuje wszystkie naklejki,
  także własne; na ciemnym tle rysowany jest jasną kreską. Ustawienie zapisuje się w mapie.
- **Nowy temat tutaj** – prawy przycisk na pustym tle → *New topic here* dodaje w miejscu kliknięcia samodzielny
  temat w stylu tematu głównego (druga warstwa, kolor kolejnej gałęzi), od którego można budować nowe drzewo
  (Tab – podtematy, Enter – kolejny taki temat).
- **Jasny interfejs** – *View → Light interface* przełącza kolory całej aplikacji (pasek tytułu, menu, narzędzia,
  panel boczny, okna) na jasne. Po wybraniu motywu *Pencil* program pyta, czy przełączyć aplikację na jasne kolory
  (a po powrocie do ciemnego motywu – czy wrócić do ciemnych); można wyłączyć pytanie (*Don't ask again*).
- Nazwy motywów są tłumaczone (*Kosmos*, *Niebieski*, *Ołówek*).

### Poprawki
- Rozwijane listy (np. *Style* naklejek, motyw) – najechana lub zaznaczona pozycja miała ciemny, prawie
  niewidoczny tekst; teraz jest jasny we wszystkich stanach.

## [1.0.7] – 2027-01-01

### Nowe
- **Import innej mapy (projektu)** – *Insert → Import map…* (Ctrl+Shift+P) dołącza wybrany plik `.bstorm`
  pod zaznaczony temat, razem z notatkami, obrazami, relacjami, ramkami i podsumowaniami. Zaimportowane tematy są
  **tylko do odczytu** i **aktualizują się z pliku przy każdym otwarciu** mapy głównej (także importy
  zagnieżdżone). Gdy pliku nie ma, pojawia się okno z nazwą pliku i folderem oraz przyciskiem *Find the file…*
  do wskazania go na dysku. Menu prawego przycisku na imporcie: *Open the imported map* (w nowym oknie),
  *Reload the imported map*, *Change the imported file…*, *Remove the import*. Przeniesienie całego folderu
  z mapami nie psuje importów (zapamiętywana jest też ścieżka względna).
- **Kopiowanie, wycinanie i wklejanie tematów z podtematami** (Ctrl+C / Ctrl+X / Ctrl+V, menu *Edit* i menu
  prawego przycisku) – także **między mapami otwartymi w różnych oknach**. Kopia zawiera notatki z grafikami,
  etykiety, linki, markery, naklejki i ilustracje oraz relacje, ramki i podsumowania leżące w całości w gałęzi.
  Wkleja się jako podtemat zaznaczonego tematu albo – *Paste here* na tle – jako temat swobodny.
- **File → New window** (Ctrl+Shift+W) otwiera kolejne okno BrainStorm.
- Tematy w schowku są też zwykłym tekstem (konspekt z wcięciami) dla innych programów, a tekst z innych
  programów wkleja się jako tematy (każda linia to temat, wcięcie = podtemat).
- **Wyszukiwanie naklejek po nazwie** – pole nad naklejkami w zakładce *Stickers* pokazuje tylko pasujące
  (nazwa polska lub angielska, albo temat, np. „zwierzęta”); polskie znaki nie są wymagane („zolw” → żółw),
  obejmuje też własne naklejki, Esc czyści pole.

## [1.0.6] – 2027-01-01

### Nowe
- **Nowe naklejki podzielone na tematy** – obok kosmicznych doszło 69 nowych: *Emocje* (11), *Zwierzęta* (10),
  *Rośliny* (10), *Budynki* (8), *Pojazdy* (8), *Przedmioty* (15, m.in. żarówka-pomysł, cel, puchar, kalendarz,
  wykres, lupa) i *Pogoda* (7). W zakładce *Stickers* każdy temat ma własną sekcję. Naklejki są wektorowe,
  ostre przy każdym powiększeniu i działają z eksportem do PNG i XMind.
- **Własne naklejki** – w zakładce *Stickers* nowa sekcja *My stickers* (*Moje naklejki*):
  *Add stickers…* dodaje obrazy z plików (albo upuść pliki na zakładkę). Obraz jest zmniejszany do 128 px
  z zachowaniem proporcji i dostępny we wszystkich mapach; prawy przycisk – zmiana nazwy lub usunięcie
  z listy. Użyte naklejki zapisują się w pliku mapy, działają z cofaniem i przechodzą przez eksport
  i import XMind.

## [1.0.5] – 2027-01-01

### Nowe
- **Polska wersja językowa i wybór języka** (*View → Language* / *Widok → Język*: English / Polski).
  Przetłumaczone są menu, pasek narzędzi, panel boczny, okna (notatki, tło, kolory tematów, okna dialogowe
  razem z przyciskami OK / Anuluj), podpowiedzi, komunikaty na pasku stanu, nazwy markerów, naklejek
  i kolorów. Zmiana działa od razu, bez ponownego uruchomienia – mapa i historia cofania zostają.
  Wybór jest zapamiętywany; przy pierwszym uruchomieniu język dobierany jest do języka systemu.
  Nowa mapa dostaje tytuły tematów w wybranym języku.
- **Tło mapy** (*View → Background…*, Ctrl+Shift+B, także w menu prawego przycisku na tle): tło motywu,
  jednolity kolor z palety (20 kolorów) lub dowolny, albo **gradient** dwóch kolorów z gotowymi presetami,
  **kątem pochylenia osi** (suwak, pole w stopniach, pokrętło) i **przesunięciem** punktu spotkania kolorów.
  Opcjonalnie gwiazdy na tle. Podgląd na żywo, jeden krok cofania. Zapis w `.bstorm`, eksport PNG i XMind.
- **Kolory tematów według warstw** (*View → Topic colors…*, Ctrl+Shift+C): zamiast kolorów gałęzi
  każda warstwa drzewa (temat centralny, tematy główne, podtematy…) może mieć własny kolor z palety,
  albo kolory są wybierane skokowo z **gradientu** – zakres dzielony na 6 kolorów, a przy więcej niż 6 warstwach
  na tyle kolorów, ile jest warstw (przeliczane dla wszystkich warstw). Podgląd na żywo, jeden krok cofania,
  zapis w `.bstorm` i eksport/import XMind.

### Poprawki
- Kolor relacji wybrany w polu *Custom* zapisywał się w formacie `rgba(…)`, przez co eksport XMind dostawał
  niepoprawny kolor. Teraz kolor zapisuje się jako `#rrggbb`, a mapy z poprzednim zapisem są naprawiane
  przy otwarciu.

## [1.0.4] – 2026-12-15

### Nowe
- **Wygląd relacji (Relationship):** kolor (10 próbek lub dowolny), przezroczystość (10–100 %),
  styl linii (ciągła, przerywana, kropkowana, kreska-kropka), grubość i groty (koniec, oba, początek, brak).
  Ustawienia w panelu bocznym po zaznaczeniu relacji oraz w menu prawego przycisku. Zapis w `.bstorm`
  i eksport/import XMind. Zaznaczona relacja zachowuje kolor i jest wyróżniona poświatą.

### Poprawki
- **Okno mieści się na ekranie laptopa.** Przy starcie okno zajmuje najwyżej 90 % użytecznej powierzchni ekranu
  (z uwzględnieniem skalowania Windows i paska zadań) i jest wyśrodkowane, więc górny pasek jest zawsze widoczny.
  Wcześniej miało stałe 1440 × 880 px i na ekranach o mniejszej wysokości wychodziło poza ekran.
- Program zapamiętuje położenie, rozmiar i maksymalizację okna; jeśli zapamiętane miejsce nie mieści się
  na żadnym monitorze (np. po odłączeniu monitora), okno wraca na środek ekranu głównego.

### Zmiany
- **Okna dialogowe w stylu aplikacji** – pytanie o zapis przy zamykaniu, *About*, skróty, błędy, zmiana nazwy
  i usuwanie ilustracji oraz wybór tematu dla linku mają własny pasek tytułu w kolorach górnego paska
  (ikona, tytuł, przycisk zamknięcia, przeciąganie za pasek) zamiast systemowego.
- **Pasek narzędzi pokazuje same ikony** – opis przycisku jest w podpowiedzi po najechaniu myszą.
  Przycisk po prawej stronie paska włącza i wyłącza opisy przycisków; wybór jest zapamiętywany
  (`~/.brainstorm/settings.properties`).

## [1.0.3] – 2026-12-14

### Nowe
- **Okno notatek.** Kliknięcie ikony notatki na temacie (albo *Notes*, Ctrl+Shift+N) otwiera notatkę
  w osobnym oknie. Do notatki można dodać **grafiki**: *Add picture…*, wklejenie ze schowka (Ctrl+V)
  lub przeciągnięcie plików. Kliknięcie miniatury pokazuje obraz w pełnym rozmiarze.
  Grafiki są zapisywane w mapie (`.bstorm`) i przenoszone do/z XMind.
- **Etykiety (Label) na spodzie tematu** – wyświetlane na dolnej krawędzi elementu, w kolorze gałęzi.
  Edycja bezpośrednio na mapie: *Label* / Ctrl+L albo dwuklik na etykietach (wartości po przecinku).
- **Podpowiedzi etykiet.** Podczas wpisywania etykiety pojawia się lista etykiet już użytych w mapie
  (najczęściej używane najpierw): ↓/↑ wybór, Enter lub Tab wstawia, Esc zamyka listę.
- Szczegółowa instrukcja użytkownika `INSTRUKCJA.md` w katalogu głównym projektu, dołączana do paczki jako `INSTRUKCJA_SZCZEGOLOWA.md`.

### Poprawki
- Etykiety zawsze trafiają do tematu, który jest zaznaczony na mapie (także przy dodawaniu z panelu bocznego).

### Zmiany
- Paczka spełnia wymagania **AppUpdatera**: `appupdater.properties`, ikona `appupdater/icon.png`
  (ikona widoczna na liście aplikacji) i instrukcja `appupdater/instrukcja.md`; obok zipa powstaje
  `BrainStorm-<wersja>.txt` z opisem zmian.
- Krótka instrukcja uzupełniona o pierwsze uruchomienie, miejsce danych i typowe problemy.

## [1.0.2] – 2026-12-14

### Nowe
- **Boundary – opis w lewym górnym rogu.** Etykieta przesłania linię ramki w połowie wysokości tekstu.
  Po utworzeniu ramki od razu otwiera się pole opisu; edycja dwuklikiem lub *Edit description*.
- **Boundary – Markers, Stickers i Illustrations.** Zaznaczona ramka przyjmuje markery, naklejkę
  albo ilustrację (panel boczny, pasek narzędzi, menu prawego przycisku: *Markers…*, *Sticker…*,
  *Illustration…*, *Clear markers*, *Remove image*).
- **Relationship do i z Boundary.** Relacja może łączyć temat z ramką, ramkę z tematem
  oraz dwie ramki (*Relationship from here* w menu ramki).

### Zmiany
- Ramka z wyższą etykietą (obrazek, kilka linii) zostawia więcej miejsca nad tematami.
- Strzałki relacji kończą się na krawędzi etykiety ramki zamiast na niej.
- Panel boczny pokazuje „Boundary: <opis>” i aktywne markery/naklejkę zaznaczonej ramki.

### Uwagi
- Eksport XMind zachowuje opis ramki; markery i obrazki ramek zapisywane są tylko w `.bstorm`.

## [1.0.1] – 2026-12-14

Pierwsze wydanie.

### Mapa myśli
- Topic, Sub-Topic, tematy swobodne (Floating), przeciąganie i przenoszenie tematów.
- Notes, Label, Link (www, plik, inny temat), Markers (priorytet, postęp, flagi, gwiazdki…),
  Stickers (kosmiczne naklejki).
- Illustration: import dowolnego obrazu, zmniejszanie do 50 px na dłuższym boku, biblioteka ilustracji.
- Summary i Boundary.
- Relationship: przerywana strzałka z opisem (dwuklik) i krzywą sterowaną dwoma wektorami
  na początku i końcu; *Reverse direction*, *Reset curve*.

### Wygląd
- Motywy **Space** i **Blue** (przełącznik *Theme*).
- Własny pasek tytułu okna dopasowany do motywu.
- Ikona aplikacji; numer wersji w tytule okna i w *Help → About*.

### Pliki
- Format `.bstorm`, eksport PNG, import i eksport **XMind** (`.xmind`, także XMind 8 `content.xml`).
- Cofnij / ponów (Ctrl+Z / Ctrl+Y).

### Dystrybucja
- `BrainStorm.exe` bez instalatora, z wbudowaną Javą, w archiwum `BrainStorm-<wersja>.zip`.
