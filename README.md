# Poprawka 1.2.1 — diagnostyka

- H (lub ustawiony skrót) ma awaryjną obsługę klawiatury; nie otwiera GUI podczas pisania na czacie.
- `/novaportfel` otwiera portfel, `/novarynekinfo` wypisuje wersję moda lokalnie.
- Po starcie sprawdź w `logs/latest.log` wpis `NovaRynek 1.2.1: client initialized`.
- W folderze mods pozostaw wyłącznie nową wersję moda oraz Fabric API zgodne z 1.21.4. Użyj pliku JAR z GitHub Actions, a nie ZIP z kodem.
- Testuj w świecie jednoosobowym przed wejściem na serwer. Dane i zakupy są lokalną symulacją.
- Pełna kompilacja i test w grze nie zostały wykonane w środowisku przygotowania tej poprawki.

# NovaRynek 1.2.1

Lokalny symulator rynku dla Minecraft Java Edition 1.21.4 / Fabric. Wygląd na bazie standardowej skrzyni 6×9 z układem na podstawie przesłanych zrzutów. Nie jest to oficjalny mod Anarchia.GG, a przykładowe oferty i zakupy nie są prawdziwymi transakcjami. Używaj jako demonstracji/testu, nie do wprowadzania innych graczy w błąd.

## Kompilacja (Windows, Linux, macOS)

Wymagania: JDK 21, Gradle 8.11.1 oraz połączenie z Internetem przy pierwszej kompilacji. Pobierz JDK z https://adoptium.net/ i Gradle z https://gradle.org/releases/ . Rozpakuj projekt, otwórz terminal w katalogu `NovaRynek` (obok `build.gradle`). Sprawdź `java -version` i `gradle -v`.

```sh
gradle build
```

Wynik: `build/libs/NovaRynek-1.2.1.jar` (nie plik `-sources.jar`). Opcjonalnie wygeneruj oficjalny wrapper:

```sh
gradle wrapper --gradle-version 8.11.1
```

Następnie na Windows: `.\gradlew.bat build`; Linux/macOS: `./gradlew build`. W archiwum nie ma binarnego wrappera ani skompilowanego moda. Do testów w środowisku deweloperskim możesz użyć `gradle runClient`.

## Instalacja i używanie

Zainstaluj profil Fabric dla Minecrafta 1.21.4 (Loader 0.16.10 lub zgodny nowszy) oraz Fabric API dla 1.21.4. Przenieś JAR moda i JAR Fabric API do folderu `mods` danego profilu. Uruchom grę i wejdź do świata.

| Komenda | Działanie |
|---|---|
| `/rynek` | Otwiera lokalny rynek. |
| `/fr` | Alias. |
| `/ah` | Nie jest obsługiwana przez NovaRynek; pozostaje komendą serwera. |
| `/fakerynek add 125000` | Kopiuje stos z głównej ręki do lokalnej konfiguracji, z ceną 125000 i nickiem gracza jako sprzedawcą. |

- LPM na ofercie: zamyka ekran, wyświetla lokalny komunikat i odtwarza dźwięk XP. Nie dodaje przedmiotu, nie zmienia XP ani prawdziwych pieniędzy i nie usuwa oferty. Zmniejsza jedynie dostępny budżet DEMO; brak środków blokuje lokalny zakup.
- Kategorie po lewej (LPM: wybierz/resetuj, PPM: podfiltr); podkategorie niestandardowe rozpoznawane po nazwie.
- Ender chest (45): własne aktywne oferty; skrzynia (46): pusta lista wygasłych. Ponowny klik wraca do rynku.
- Tabliczka (47): wpisz nazwę produktu, Enter kończy wpisywanie, PPM czyści filtr.
- Slimeball (48/50): poprzednia/następna strona; na ostatniej stronie 50 odświeża konfigurację.
- Bariera (49): zamyka ekran. Książka (52): pomoc. Repeater (53): przełącza sortowanie.
- 28 ofert na stronę. Przykładowy JSON ma 32 oferty, w tym czek demonstracyjny. Jeżeli istnieje stara konfiguracja, zrób kopię i usuń ją, aby odtworzyć nowy zestaw przykładowy.
- PPM na ofertach, przeciąganie, klawisze numeryczne, Shift, wyrzucanie przedmiotów: brak transferów; wyświetlony ekwipunek jest tylko podglądem.

## Konfiguracja

`config/fakerynek.json` tworzy się automatycznie przy pierwszym otwarciu rynku lub komendzie add, w katalogu instancji gry (w zwykłym launcherze na Windows najczęściej `%APPDATA%\.minecraft\config\fakerynek.json`). Przykład znajduje się też w `src/main/resources/assets/novarynek/default-market.json`.

```json
{
  "offers": [
    {
      "seller": "DemoGracz",
      "price": 150000,
      "stack": {
        "id": "minecraft:netherite_sword",
        "count": 1,
        "components": {
          "minecraft:custom_name": "{\"text\":\"Miecz Nova\",\"color\":\"aqua\",\"italic\":false}",
          "minecraft:enchantments": {"levels": {"minecraft:sharpness": 5}},
          "minecraft:lore": ["{\"text\":\"Własny opis\",\"color\":\"gray\",\"italic\":false}"]
        }
      }
    }
  ]
}
```

W Minecraft 1.21.4 `custom_name` i elementy `lore` w konfiguracji są ciągami znaków z zapisanym wewnątrz JSON-em tekstu (stąd znaki `\"`).

Najłatwiej dodawać przedmioty za pomocą `/fakerynek add <cena>` — kodek `ItemStack.CODEC` serializuje stos wraz z komponentami danych (w tym zaklęciami, nazwą, lore, `minecraft:custom_data`, liczbą sztuk). Nie edytuje trzymanego przedmiotu. W wersjach 1.20.5+ komponenty zastępują dawny format `tag`/NBT przedmiotów. Dane wymagające rejestrów lub zasobów konkretnego serwera mogą nie być dostępne w innym świecie. Uszkodzone/niedostępne wpisy są pomijane z ostrzeżeniem; uszkodzony cały JSON nie jest nadpisywany przez add.

Dodaj do tablicy `offers` maksymalnie 10000 wpisów z dodatnią całkowitą ceną. Aby wyczyścić rynek, zapisz `{"offers":[]}`. Odśwież kulką szlamu na ostatniej stronie lub ponownie otwórz rynek. MarketScreen dopisuje lore rynku do kopii przedmiotu, pozostawiając oryginalny opis w pliku. Czas wygaśnięcia jest stałym tekstem 23h 59m.

## Architektura i ograniczenia

- Fabric API client commands v2; otwarcie odroczone do końca ticka, aby czat zdążył się zamknąć.
- Zwykły `Screen` rysuje teksturę vanilla `generic_54.png`; nie ma serwerowego `ScreenHandler`, identyfikatora synchronizacji, wywołań `clickSlot`, `closeHandledScreen` ani kodu wysyłającego pakiety.
- Lokalny `ChatHud` i `SoundManager` obsługują komunikat i dźwięk. Gra nadal wysyła swoje zwykłe pakiety połączenia z serwerem (np. keepalive); mod nie wysyła pakietów związanych z rynkiem.
- Układ zbliżony do przesłanych zrzutów, z oznaczeniem DEMO. Liczniki dotyczą lokalnych ofert. Nie ma integracji z ekonomią, wymianami ani przedmiotami serwera.
- Projekt źródłowy przygotowany dla Yarn 1.21.4+build.8 / Loom 1.9.2 / Fabric API 0.119.2+1.21.4. W środowisku przygotowania nie było Gradle ani dostępu do repozytoriów zależności, więc pełna kompilacja i test w grze nie zostały wykonane.

## Test ręczny po kompilacji

1. Otwórz `/fr` w świecie testowym, sprawdź tytuł, 54 sloty, ikonki i tooltipy.
2. Kliknij PPM, przeciągnij, użyj Shift/klawiszy numerycznych i sprawdź brak zmian ekwipunku.
3. Kliknij LPM na ofercie, sprawdź lokalny komunikat, dźwięk i brak zmiany stanu ekwipunku oraz XP.
4. Zapisz nazwany/zaklęty przedmiot przez add, otwórz rynek, przełącz własne aukcje, sprawdź nazwę, lore, liczbę sztuk i enchanty. Zrestartuj grę i sprawdź trwałość zapisu.
5. Edytuj cenę w JSON i użyj kulki szlamu na ostatniej stronie. Sprawdź działanie przy uszkodzonym JSON, a następnie przywróć poprawny plik.
6. Na własnym serwerze testowym sprawdź, że `/ah` działa jak przed instalacją oraz że operacje w lokalnym GUI nie wywołują serwerowych akcji kontenera.

## Portfel pod H (nowość w 1.2.1)

- H otwiera okno portfela, H lub Esc zamyka. Klawisz można zmienić w ustawieniach sterowania (NovaRynek). H działa też w widoku rynku poza trybem wyszukiwania.
- Szmaragd pokazuje dostępne środki DEMO, sztabka złota budżet początkowy, papier sumę wydatków. Przycisk Rynek otwiera lokalny rynek.
- Domyślny budżet wynosi 1 000 000 $. Komenda `/novaportfel ustaw 5000000` ustawia 5 000 000 $ i zeruje wydatki. Dopuszczalny budżet: 0–999 999 999 999 $.
- Plik `config/novarynek-wallet.json` zapisuje lokalny budżet i wydatki między uruchomieniami. Jest wspólny dla światów tej instancji gry. Nie jest to saldo serwera. Przykład: `{"limit":1000000,"spent":0}`.
- Zakup na `/fr` lub `/rynek` odejmuje cenę z dostępnego budżetu; przy niewystarczających środkach lub błędzie zapisu zakup nie następuje. Oferta pozostaje na rynku.
- EasyCzek nie jest zależnością; nie ma adaptera, odczytu jego plików ani komunikacji z nim. Oba mody mogą działać niezależnie (kompatybilność runtime nieprzetestowana).

## GitHub Actions

Projekt zawiera `.github/workflows/main.yml`. Wgraj zawartość głównego katalogu projektu (łącznie z ukrytym `.github`) do repozytorium i uruchom Actions → Build NovaRynek. Pobierz artefakt NovaRynek-1.2.1 po pomyślnej kompilacji. Workflow nie wymaga lokalnej instalacji Gradle.

## Test portfela

1. Otwórz H, sprawdź saldo 1 000 000 $ przy nowym pliku.
2. Ustaw `/novaportfel ustaw 5000000`, sprawdź saldo 5 000 000 $.
3. W `/fr` kup ofertę za cenę mniejszą niż saldo; otwórz H i sprawdź różnicę oraz wydatki. Uruchom grę ponownie i sprawdź trwałość danych.
4. Ustaw budżet 0 i kliknij ofertę: GUI pozostaje otwarte z błędem niewystarczających środków.
5. Zweryfikuj, że prawdziwy ekwipunek i saldo nie zmieniają się, a `/ah` nadal działa niezależnie.
