# Etap 2: logo kanałów

Status: zatwierdzony 2026-12-28.

## Cel
Tuner nie podaje żadnych logo, więc pasek i EPG pokazują same nazwy. Aplikacja ma pokazywać logo
kanałów z projektu picons/picons, wbudowane w APK.

## Zakres: jeden PR
1. **Pliki.** Jednorazowy skrypt w `local/` pobiera z picons gotowe PNG na ciemne tło, dopasowuje je
   do kanałów po nazwie i zapisuje w `local/logos/` jako zasoby `logo_<nazwa>.png`. Wyjątki od
   dopasowania są zapisane w skrypcie. Wybrane logo są przejrzane wzrokowo.
2. **Budowanie.** Gradle dołącza `local/logos/` do zasobów, jeśli katalog istnieje. Bez niego
   aplikacja buduje się normalnie i pokazuje nazwy.
3. **Aplikacja.** Nowa klasa zamienia nazwę kanału na nazwę zasobu. Gdy logo jest w APK, aplikacja go
   używa, a gdy nie, pyta tuner jak dotąd.

## Wygląd
Na pasku logo jest obok nazwy. W EPG zastępuje nazwę, jak w oryginale. Numer kanału zostaje w obu
miejscach. Kanał bez logo wygląda tak jak dotąd.

## Poza zakresem
Pobieranie logo przez aplikację, logo w systemowych miejscach czytających bazę tunera (wyszukiwarka,
sesja multimedialna), oceny IMDb.

## Ograniczenia
- Repo jest publiczne: bez plików logo, listy kanałów i wyjątków, które ją zdradzają.
- Logotypy to znaki towarowe; licencja picons (GPL-3.0) nie daje do nich praw. APK z logo nie jest
  publikowane.
- Zmiany w plikach AOSP są małe.

## Sprawdzenie
Testy jednostkowe zamiany nazw, budowanie z logo i bez nich, pasek i EPG na dekoderze.

## Rozważone podejścia
- PNG wbudowane w APK, trzymane poza repo: **wybrane** przez użytkownika. Bez nowych bibliotek, logo
  przetrwają ponowną instalację. Nowe logo wymaga przebudowania aplikacji.
- Pliki wgrywane przez ADB do katalogu aplikacji: osobny krok, pliki znikają po odinstalowaniu.
- Pobieranie przez aplikację: działa bez komputera, ale wymaga obsługi SVG, sieci i odświeżania.
