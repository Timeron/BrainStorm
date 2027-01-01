# BrainStorm – krótka instrukcja

BrainStorm to narzędzie do tworzenia map myśli z motywem kosmicznym („Space”) lub niebieskim („Blue”).
Wymienia mapy z programem XMind.

## Pierwsze uruchomienie
Uruchom `BrainStorm.exe` z folderu aplikacji (Java nie jest wymagana, jest wbudowana).
Otworzy się nowa mapa z tematem centralnym i czterema tematami głównymi.
Przykładową mapę pokazuje *Help → Open demo map*.

## Tematy (węzły)
| Czynność | Jak |
|---|---|
| Nowy temat (rodzeństwo) | **Enter** (Shift+Enter – przed zaznaczonym) |
| Podtemat (Sub-Topic) | **Tab** lub **Insert** |
| Temat swobodny (Floating) | dwuklik na pustym tle |
| Nowy temat w stylu tematu głównego | prawy przycisk na pustym tle → *New topic here*; Tab dodaje do niego podtematy |
| Edycja tytułu | **F2**, dwuklik albo po prostu zacznij pisać |
| Usunięcie | **Delete** |
| Nawigacja | strzałki |
| Przenoszenie | przeciągnij temat na inny; daleko na puste tło → temat swobodny |
| Zaznaczenie wielu | **Ctrl+klik** |

## Elementy tematu (pasek narzędzi / menu Insert / panel boczny)

Pasek narzędzi pokazuje same ikony (nazwa w podpowiedzi po najechaniu myszą). Przycisk na prawym
końcu paska włącza opisy przycisków.
- **Notes** (Ctrl+Shift+N) – notatka w osobnym oknie: tekst i **grafiki** (*Add picture…*, Ctrl+V,
  przeciągnięcie plików). Kliknięcie ikony notatki na temacie otwiera okno; zamknięcie okna zapisuje.
- **Label** (Ctrl+L) – etykiety wyświetlane na dolnej krawędzi tematu; wpisz je po przecinku.
  Dwuklik na etykietach pozwala je zmienić. Podczas pisania program podpowiada etykiety już użyte
  w mapie: ↓/↑ wybór, Enter lub Tab wstawia, Esc zamyka listę.
- **Link** (Ctrl+K) – adres www, plik lub inny temat mapy; kliknięcie ikony otwiera link.
- **Markers** (Ctrl+Shift+M) – priorytet, postęp, flagi, gwiazdki itp.
- **Stickers** (Ctrl+Shift+T) – 83 naklejki w tematach (kosmos, emocje, zwierzęta, rośliny, budynki, pojazdy, przedmioty, pogoda) z wyszukiwaniem po nazwie oraz **własne naklejki** (*My stickers → Add stickers…* lub upuszczenie plików; obraz do 128 px, zapisywany w mapie i dostępny we wszystkich mapach).
- **Illustration** (Ctrl+Shift+I) – import dowolnego obrazu; zmniejszany do 50 px na dłuższym boku
  i dostępny potem z listy w zakładce *Illustrations*. Obrazy można też upuścić na temat.

## Połączenia i grupowanie
- **Relationship** (Ctrl+Shift+R) – strzałka między dwoma tematami. Dwuklik na strzałce = opis.
  Po zaznaczeniu strzałki przeciągaj dwa uchwyty (wektory przy początku i końcu), aby zmienić krzywą.
  Prawy przycisk: *Reverse direction*, *Reset curve*.
  **Wygląd:** zaznacz strzałkę – w panelu bocznym ustawisz kolor, przezroczystość, styl linii
  (ciągła / przerywana / kropkowana / kreska-kropka), grubość i groty. To samo w menu prawego przycisku.
  Relacja może zaczynać się i kończyć także na ramce **Boundary**: zaznacz ramkę i użyj *Relationship*
  (albo *Relationship from here* z menu prawego przycisku), potem kliknij temat lub inną ramkę.
- **Summary** (Ctrl+]) – podsumowanie zaznaczonych tematów-rodzeństwa.
- **Boundary** (Ctrl+B) – ramka wokół zaznaczonych tematów. Opis wyświetla się w lewym górnym rogu
  (dwuklik na ramce = edycja). Po zaznaczeniu ramki zakładki *Markers*, *Stickers* i *Illustrations*
  dodają do jej opisu markery, naklejkę lub ilustrację (także z menu prawego przycisku).

## Widok
- Ctrl+kółko – zoom, kółko / przeciąganie tła – przesuwanie, Ctrl+9 – dopasuj mapę, Ctrl+H – wyśrodkuj.
- Język: *View → Language* / *Widok → Język* – English lub Polski; zmiana działa od razu i jest zapamiętywana.
- Motyw: lista *Theme* na pasku narzędzi lub *View → Theme* (Space / Blue / Pencil – szkic ołówkiem na papierze, cieńsze linie na kolejnych poziomach).
- Jasny interfejs: *View → Light interface*; przy zmianie motywu na *Pencil* (i z powrotem) program pyta, czy przełączyć kolory aplikacji.
- Styl naklejek: lista *Style* w zakładce *Stickers* – *As the theme says* (szkic w motywie Pencil), *Colour* lub *Sketch (pencil)*.
- Tło mapy: *View → Background…* (Ctrl+Shift+B) – tło motywu, kolor z palety albo gradient
  z ustawieniem kąta osi i przesunięcia; podgląd na żywo, *Apply* zapisuje.
- Kolory tematów: *View → Topic colors…* (Ctrl+Shift+C) – według gałęzi (motyw), według warstw
  (kolor dla każdego poziomu drzewa) albo z gradientu dzielonego na 6 kroków (lub na liczbę warstw, gdy jest ich więcej).

## Pliki
- **Ctrl+N / Ctrl+O / Ctrl+S** – nowa mapa / otwórz / zapisz (format `.bstorm`).
- **Ctrl+E** – eksport mapy do obrazu PNG.
- **Ctrl+Shift+O / Ctrl+Shift+E** – import / eksport formatu **XMind** (`.xmind`).
- **Ctrl+Z / Ctrl+Y** – cofnij / ponów.
- **Ctrl+C / Ctrl+X / Ctrl+V** – kopiuj / wytnij / wklej temat ze wszystkimi podtematami (z notatkami, naklejkami,
  relacjami i ramkami wewnątrz gałęzi) – także do innej mapy w innym oknie. **File → New window** (Ctrl+Shift+W)
  otwiera drugie okno. Tekst z innych programów wkleja się jako tematy (wcięcia = podtematy).
- **Insert → Import map…** (Ctrl+Shift+P) – dołącza inną mapę `.bstorm` pod zaznaczony temat. Zaimportowane
  tematy są tylko do odczytu i aktualizują się z pliku przy każdym otwarciu mapy; gdy pliku brak, program pokazuje
  jego nazwę i folder oraz pozwala wskazać go na dysku (*Find the file…*). Prawy przycisk na imporcie:
  *Open the imported map* (edycja w nowym oknie), *Reload*, *Change the imported file…*, *Remove the import*.

Pełna lista skrótów: *Help → Keyboard shortcuts*. Wersja programu: *Help → About*.

## Gdzie są dane
- **Mapy** (`.bstorm`) zapisujesz tam, gdzie wskażesz w oknie *Save*. Ilustracje są zapisywane wewnątrz pliku mapy.
- **Lista ilustracji** (biblioteka zaimportowanych obrazów) leży w `%USERPROFILE%\.brainstorm\illustrations`.
- Program nie zapisuje niczego w swoim folderze, więc aktualizacja nie usuwa Twoich danych.

## Typowe problemy
| Problem | Rozwiązanie |
|---|---|
| Nie widać mapy | **Ctrl+9** dopasowuje widok, **Ctrl+H** wyśrodkowuje temat centralny. |
| Temat odłączył się od drzewa | Przeciągnij go z powrotem na temat-rodzica albo cofnij (**Ctrl+Z**). |
| Nie da się dodać Summary / Boundary dla kilku tematów | Tematy muszą mieć wspólnego rodzica (Ctrl+klik na rodzeństwie). |
| Antywirus zgłasza `BrainStorm.exe` | Plik nie jest podpisany cyfrowo; zgłoś fałszywy alarm albo dodaj wyjątek. |
| Brakuje arkuszy po imporcie z XMind | Importowany jest tylko pierwszy arkusz. |
