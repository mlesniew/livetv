# Oceny IMDb

Status: zatwierdzony 2026-12-29. Wygląd kafelka i dopasowanie filmów zmienione tego samego dnia po
uwagach użytkownika.

## Cel
Na liście EPG same tytuły i opisy często nic nie mówią. Dziś trzeba sprawdzać film na telefonie i
słaby odrzucić. Ocena ma być widoczna od razu na liście.

Porażką byłaby ocena innego filmu: lepiej nie pokazać żadnej niż złą.

## Zakres
1. **Dane.** Skrypt na komputerze robi z plików IMDb jeden mały plik w `local/`: tytuły, rok, rodzaj,
   ocena, liczba głosów, obsada, postacie i liczba odcinków. Gradle dołącza go do APK, jeśli istnieje.
   Bez niego aplikacja buduje się i działa jak dotąd.
2. **Dopasowanie.** Nowe klasy łączą programy z EPG z tym plikiem, w tle, i pamiętają wynik.
3. **Wygląd.** Ocena jest w dwóch miejscach w EPG i na pasku kanału:
   - na kafelku, małym tekstem tuż pod tytułem: `★ 7,2`. Tytuł się nie zmienia (ocena w jednej linii z
     tytułem psuła czytelność);
   - w szczegółach, razem z rokiem: `IMDb 7,2 (2013)`. Rok pozwala zauważyć pomyłkę;
   - na pasku kanału, obok godziny: `★ 7,2`.

## Które programy
- Serialem jest program z numerem odcinka lub sezonu, z każdego gatunku oprócz `NEWS`. Obejmuje to
  serie dokumentalne i rozrywkowe, np. „Farma Clarksona”. Bez wykluczenia `NEWS` program „24 godziny”
  dostałby ocenę serialu „24”.
- Filmem jest program z gatunku `MOVIES` bez takiego numeru, trwający co najmniej 70 minut.
- Film szuka tylko wśród filmów, serial tylko wśród seriali.

Ocena wymaga co najmniej 50 głosów.

## Dopasowanie filmu
1. Nazwa pasma z początku tytułu („Kino nocne - ”) jest odcinana według krótkiej listy. Nieznane pasmo
   poznajemy po słowie („hit”, „kino”, „gwiazdy”, „wieczór”), ale najpierw szukamy całego tytułu.
   „Morderstwa we Francji - Le Mans” to nie pasmo. Cyfra na końcu pasuje też do rzymskiej („Rocky 5”).
2. Tytuł jest porównywany z polskim, oryginalnym i głównym tytułem z IMDb, bez wielkości liter, znaków
   diakrytycznych i interpunkcji.
3. Jeden kandydat: jest wybrany, chyba że opis podaje znanych IMDb aktorów i żaden w nim nie gra.
4. Kilku kandydatów: wygrywa jedyny, w którym gra aktor z opisu. Jeśli opis nie podaje w nawiasach
   znanych aktorów, rozstrzyga pierwsza wskazówka, która wskazuje jeden film:
   - osoba wymieniona w tekście z imienia i nazwiska, także odmieniona;
   - postacie z opisu: co najmniej dwa trafienia i dwa razy więcej niż następny;
   - długość: odpada film dłuższy niż program;
   - liczba głosów, tylko gdy jest 10 razy większa niż u następnego, a opis wymienia postać z tego filmu
     i żaden inny nie pasuje lepiej. Tak wygrywa „Wielki Gatsby” z 2013 r. Sama popularność się myli,
     nawet przy przewadze 21 razy.

## Dopasowanie serialu
1. Nazwa to początek tytułu przed numerem sezonu lub odcinka. Jeśli taka nazwa nie istnieje, od końca
   odpadają kolejne części po „ - ”, bo bywa tam tytuł odcinka. Sam tytuł odcinka nigdy nie jest nazwą.
2. Jeden kandydat jest wybrany.
3. Kilku kandydatów: opisy wszystkich odcinków z EPG są porównywane z nazwami postaci. Wygrywa serial z
   co najmniej dwoma trafieniami i dwa razy większą ich liczbą niż następny.
4. Jeśli żaden nie ma dwóch trafień, odpadają seriale, w których numer odcinka z EPG jest ponad trzy
   razy większy niż liczba odcinków w IMDb. Ocena jest, gdy zostanie jeden. Ta reguła jest druga, bo
   IMDb nie ma wszystkich odcinków polskich seriali.
5. Poza gatunkami `MOVIES` i `FAMILY_KIDS` reguła trzykrotności obowiązuje także jedynego kandydata.
   Odrzuca np. „Interwencję” (odcinek 586), którą tytuł łączy z ośmioodcinkowym serialem.
6. Pokazujemy ocenę całego serialu, nie odcinka.

## Pomiar
EPG z dekodera na tydzień, pliki IMDb z 2026-12-29:

| | Z oceną | Bez oceny |
|---|---|---|
| Filmy (360 tytułów, bez progu głosów) | ok. 75% | brak kandydata 14%, niepewne 11% |
| Seriale, `MOVIES` i `FAMILY_KIDS` (3194 emisje) | 59% | brak kandydata 21%, za mało głosów 16%, niepewne 4% |

W pozostałych gatunkach ocenę dostają 23 serie (225 emisji). Większość tych programów nie ma w IMDb
wpisu pod polską nazwą. Po obu regułach na liście nie widać błędnych trafień.

Filmy z jednym kandydatem: aktorzy zgadzali się w 96 z 97 sprawdzonych. Najpopularniejszy z kilku
kandydatów był zły w 9 z 55 przypadków.

Po zmianie dopasowania ocenę ma 85% tytułów filmów. Próba: filmy z oceną dopasowano jeszcze raz bez
aktorów w nawiasach. 293 wyniki były takie same, 11 bez oceny, żadnego błędnego.

## Ograniczenia
- Dane IMDb są do użytku osobistego i niekomercyjnego: plik nie trafia do repo, a APK z nim nie jest
  publikowany.
- EPG ma się otwierać i przewijać tak płynnie jak dotąd. Ocena może pojawić się chwilę później.
- Zmiany w plikach AOSP są małe. Java 8, bez nowych bibliotek.
- Program zablokowany nie pokazuje oceny.

## Poza zakresem
Menu, filtrowanie i sortowanie po ocenie, oceny odcinków, filmy dokumentalne
spoza gatunku `MOVIES`, pobieranie danych przez aplikację. Oceny odświeża przebudowanie aplikacji.

## Do decyzji wykonawcy
Format pliku, lista pasm, sposób przechowywania wyników oraz to, czy użyć w szczegółach gotowego
miejsca na `CriticScore`, czy własnego tekstu. Rozmiar pliku trzeba zmierzyć: same tytuły i oceny to
ok. 4 MB przed kompresją, obsada i postacie dojdą.

## Sprawdzenie
Testy jednostkowe odczytu tytułów i obu dopasowań, w tym „Joker”, „Na sygnale” i „Kamerdyner”. Budowanie
z plikiem i bez niego. Na dekoderze: kafelki, szczegóły i płynność EPG.

## Rozważone podejścia
- Plik z IMDb wbudowany w APK: **wybrane** przez użytkownika. Bez kluczy, limitów i sieci. Nowe oceny
  wymagają przebudowania.
- TMDb i OMDb przez internet, podobnie jak Jellyfin: świeże oceny, ale dwa klucze, zapytania i pamięć
  podręczna, a problem tych samych tytułów zostaje.
- Pobieranie plików IMDb na dekoder: odpada, sam plik z tytułami ma 530 MB.
