# Etap 1: własna aplikacja TV

Status: zatwierdzony 2026-12-28.

## Cel
Własna, otwarta aplikacja TV na dekoder Canal+ (Android TV 10, armeabi-v7a) zamiast aplikacji
o zamkniętym kodzie. Na razie dla jednego użytkownika, instalowana przez ADB, bez Sklepu Play.

## Zakres: cztery osobne PR-y, po kolei
1. **Tożsamość.** `applicationId` to `io.github.mlesniew.livetv`; pakiet Javy `com.android.tv` zostaje,
   żeby dało się pobierać zmiany z oryginału. Własne nazwy dostawców danych i uprawnień. README, AGENTS.md.
   Sprawdzenie, czy aplikacja sama prosi o `READ_TV_LISTINGS`.
2. **Ułatwienia dostępu.** Wspólne sprawdzenie „czy działa czytnik ekranu” (`FEEDBACK_SPOKEN` lub
   touch exploration) zamiast `AccessibilityManager.isEnabled()`. Usługa przechwytująca klawisze
   nie zmienia interfejsu. Stan jest sprawdzany przy użyciu, bo system nie powiadamia o włączeniu
   drugiej usługi. Mały zestaw testów w Gradle. Przegląd zmiany przez jednego subagenta.
3. **Opisy.** Gdy krótki opis jest pusty lub ma same spacje, interfejs pokazuje długi, w EPG i na pasku.
   Limity linii bez zmian (2 i 3).
4. **Ponowny pasek.** Gdy przy przełączeniu kanału nie było programu, a dojdzie w ciągu 60 s,
   pasek pokazuje się raz na zwykły czas. Kolejne przełączenie zeruje stan.

## Poza zakresem
Logo kanałów (etap 2, źródło: picons/picons, pliki w pamięci aplikacji, nie w repo), oceny IMDb
(na końcu), stare testy AOSP, kontrola rodzicielska.

## Ograniczenia
- Repo jest publiczne: bez adresów IP, numerów seryjnych, listy kanałów i logotypów.
- Usługa ułatwień dostępu launchera zostaje włączona.
- Każda zmiana jest sprawdzana na dekoderze przed scaleniem.

## Rozważone podejścia (pasek)
- Wspólne sprawdzenie czytnika ekranu: **wybrane**, naprawia też nawigację w EPG.
- `force_auto_hide` włączone na stałe: zmienia czasy menu, nie naprawia EPG.
- Wyjątek dla jednej usługi: psuje się przy każdej innej podobnej usłudze.
