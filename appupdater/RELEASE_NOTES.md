# BrainStorm – Release Notes

Zmiany przygotowane do kolejnego wydania wpisuj w sekcji **[Unreleased]**.
Skrypt `scripts/deploy.py` przy budowaniu paczki zamienia ją na sekcję z numerem wersji i datą
i dołącza ten plik do archiwum zip.

## [Unreleased]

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
