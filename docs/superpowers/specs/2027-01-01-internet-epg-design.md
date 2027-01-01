# EPG z internetu

Status: zatwierdzony 2027-01-01.

## Cel
Na niektórych dekoderach tuner wczytuje EPG tak wolno, że przewodnik ma stałe luki, a aplikacja nie może
tego naprawić. Przewodnik, baner i oceny IMDb mają móc korzystać z danych z internetu.

Porażką byłby program z innego kanału albo przewodnik wolniejszy niż dotąd.

## Zakres
1. **Ustawienie** „Źródło przewodnika”: „Tuner” (domyślnie) albo „Internet”. Zmiana działa od razu.
2. **Bez mieszania.** W trybie „Internet” programy pochodzą tylko z internetu. Kanał, którego nie ma w
   źródle, dziura w źródle i czas po końcu pobranych danych pokazują „Brak informacji”.
   W trybie „Tuner” wszystko działa jak dotąd i nic nie jest pobierane.
3. **Pobieranie** `https://epg.ovh/pl.gz`: po starcie aplikacji lub włączeniu trybu, jeśli od ostatniego
   udanego sprawdzenia minęła doba, i dalej raz na dobę. Żądanie warunkowe (ETag). Po błędzie ponowna
   próba za godzinę. Zmiana listy kanałów wymusza pełne pobranie. Listy kanałów nigdzie nie wysyłamy.
4. **Zapis.** XML (ok. 74 MB) jest czytany strumieniowo. Zostają tylko kanały użytkownika, w jednym pliku
   w katalogu aplikacji, pod znormalizowaną nazwą kanału. Nieudane pobranie nie niszczy starego pliku.
5. **Dopasowanie** po nazwie bez wielkości liter, znaków diakrytycznych, interpunkcji i słów typu „HD”,
   „TV”, „PL”. Gdy pasuje kilka kanałów źródła, wygrywa ten z największą liczbą programów.

## Programy
- Opis będący reklamą źródła („EPG.OVH stworzyliśmy…”) jest pomijany.
- `EpgText` nie dotyka danych z internetu.
- Numer sezonu i odcinka trafia do tytułu („Tytuł, s. 2, odc. 5”), a kategorie są tłumaczone na gatunki
  TvContract, bo tego wymaga dopasowanie ocen IMDb. `ProgramRatings` czyta programy z wybranego źródła.
- Identyfikatory są ujemne, więc nie mylą się z TvProvider. Programy są oznaczone jako nienagrywalne: DVR
  szuka programu w TvProvider i usunąłby takie nagranie.

## Poza zakresem
Nagrywanie programów z internetu, DVR, osobne zapytania wyszukiwarki, plakaty, inne źródła i
uzupełnianie jednego źródła drugim.

## Ograniczenia
Java 8, bez nowych bibliotek. Logika w nowych klasach, w `ProgramDataManager` tylko wybór źródła w
czterech odczytach. Na dekoderze jest mało wolnej pamięci.

## Rozważone podejścia
- Wybór jednego źródła przy odczycie: **wybrane** przez użytkownika, najprostsze.
- Tuner uzupełniany internetem: mniej „Brak informacji”, ale trzeba przycinać nakładające się programy.
- Zapis do TvProvider: odpada, aplikacja nie ma uprawnienia do wpisów kanałów tunera.

## Do decyzji wykonawcy
Format pliku, podział na klasy, tabela kategorii.

## Sprawdzenie
Testy jednostkowe odczytu XMLTV i dopasowania nazw. Na dekoderze: czas pobierania, pamięć, płynność,
przełączanie źródła, praca bez internetu, przewodnik i baner.
