# Overtid – designspesifikasjon (retning A «Night Shift»)

Android-app for å registrere overtid. Mørkt tema, ett aksent (rav). Språk: norsk bokmål (`nb`).
Anbefalt stack: Kotlin + Jetpack Compose + Material 3, Room for lagring.

## Fargetokens

| Token | Hex | Bruk |
|---|---|---|
| background | `#121314` | Skjermbakgrunn |
| surface | `#1C1E20` | Kort, månedstotal, piltaster |
| navBackground | `#17181A` | Bunnmeny |
| outline | `#2A2C2F` | Kanter, skillelinje over bunnmeny/under header |
| divider | `#222427` | Linjer mellom dager i loggen |
| onBackground | `#F2F0EA` | Hovedtekst |
| muted | `#9A9C9E` | Sekundærtekst, helgedager, inaktiv fane |
| subtle | `#C9C7C0` | «Registrert i dag»-linjen |
| clockIdle | `#5E6064` | Tidtakeren når den ikke går |
| accent | `#FFB547` | START-knapp, aktiv fane, månedstotal |
| onAccent | `#1A1300` | Tekst på START-knappen |
| accentContainer | `#3A2E17` | Pille bak aktivt fane-ikon |
| accentHalo | `#2A2216` | 10 dp ring rundt START-knappen |
| stop | `#FF8A76` | STOPP-knappen (kant + tekst) |

## Typografi

Font: **Inter** (legg i `res/font` eller bruk downloadable Google Fonts). Alle tall bruker
tabulære sifre (`fontFeatureSettings = "tnum"`) så tidtakeren ikke hopper.

| Rolle | Størrelse | Vekt | Annet |
|---|---|---|---|
| Tidtaker | 64 sp | 500 | letterSpacing −0.04em, tnum |
| START/STOPP | 28 sp | 700 | letterSpacing 0.12em |
| Saldo (bank) | 40 sp | 500 | accent, tnum |
| Dato-overskrift | 26 sp | 500 | |
| Månedsnavn (logg) | 24 sp | 500 | |
| Månedstotal | 20 sp | 500 | accent, tnum |
| Brødtekst / status | 15 sp | 400 | |
| Overline («OVERTID», kolonnetitler) | 12–13 sp | 400 | UPPERCASE, letterSpacing 0.12–0.14em, muted |
| Fane-etiketter | 13 sp | 500 | |

## Navigasjon

Material 3 `NavigationBar` med tre faner, bakgrunn `navBackground`, 1 dp `outline` over:
1. **Tidtaker** – klokke/stoppeklokke-ikon
2. **Logg** – kalender-ikon
3. **Bank** – bank-ikon

Aktiv fane: ikon og tekst i `accent`, indikatorpille 64×32 dp i `accentContainer`.
Inaktiv: `muted`. Strek-ikoner (outlined), 22 dp.

## Skjerm 1 – Tidtaker

Vertikal layout, `background`:
- **Header** (padding topp 56 dp, sider 28 dp): «OVERTID» (overline), under den dagens dato,
  f.eks. «Mandag 2. november».
- **Midt (sentrert, 56 dp mellomrom mellom blokkene):**
  1. Tidtaker `HH:MM:SS`. Farge `clockIdle` når stoppet (viser 00:00:00), `onBackground` når den går.
     Under: statuslinje 15 sp muted – «Ikke startet» eller «Timer startet 21:24».
  2. **Stor rund knapp, 232 dp.**
     - Stoppet: fylt `accent`, tekst «START» i `onAccent`, 10 dp ring i `accentHalo` rundt.
     - Går: transparent fyll, 6 dp innvendig kant i `stop`, tekst «STOPP» i `stop`.
     - Samme knapp starter og stopper.
     - Hvert trykk: «squish» på hele knappen (skala 1,00 → 0,86 → 1,07 → 1,00 over 450 ms) og fargeovergang
       over 250 ms. Teksten byttes umiddelbart. Haptikk: `CONFIRM` ved start, `REJECT` ved stopp.
     - Mens den går: en myk ring i `stop` vokser fra knappens kant til radius 150 dp og tones ut fra
       alfa 0,7 til 0 (1600 ms, lineært, gjentas).
     - Hvis systemets animasjonsskala er 0: ingen squish eller puls, og fargene byttes umiddelbart.
  3. «Registrert i dag **1 t 30 min**» – 15 sp `subtle`, verdien i `onBackground`. Inkluderer pågående økt live.

## Skjerm 2 – Logg

- **Header** (padding 48/20/16 dp, 1 dp `outline` under):
  - Rad: ‹-knapp, månedsnavn (24 sp) med år under (13 sp muted), ›-knapp.
    Pilknappene er 44 dp sirkler, `surface` med 1 dp `outline`.
    contentDescription «Forrige måned» / «Neste måned».
  - Kort (`surface`, radius 14 dp, padding 12×16): venstre «Totalt · N dager» (muted),
    høyre månedstotal `H t MM min` i `accent`.
- **Liste** (scroller, sidepadding 20 dp):
  - Kolonnetitler: «DAG» | (tom) | «OVERTID LOGGET» (høyrejustert).
  - Én rad per dag i måneden, 40 dp høy, 1 dp `divider` under.
    Kolonner: dagnummer `01`–`31` (44 dp, tnum) | ukedag `Man Tir Ons Tor Fre Lør Søn` (56 dp, muted, 14 sp) | tid høyrejustert `H t MM min` (tnum) som knapp (32 dp pille, `surface` med 1 dp `outline`).
  - Helgedager: dagnummer i `muted`.
  - **Dager uten registrering: tom celle** (raden vises, men ingen verdi).
  - Etter siste dag: tekstknappen «+ Legg til økt manuelt» (muted). Vises ikke på fremtidige måneder.
  - Under den: tekstknappene «Eksporter økter og uttak (CSV)» og «Importer økter og uttak (CSV)» (muted). Vises på alle måneder.
- Starter på inneværende måned.

## Skjerm 3 – Bank

- **Header** (samme padding som Tidtaker): «I BANKEN» (overline), saldoen i `accent` (`stop` hvis negativ), og under
  den «Opptjent 20 t 00 min · Tatt ut 7 t 30 min» (muted). Så knappen «Ta ut timer», fylt `accent` i full bredde.
- **Liste** «UTTAK», nyeste først: type og dato til venstre, varighet, rediger og slett til høyre.
  Uten uttak: «Ingen uttak ennå». Sletting må bekreftes og legger timene tilbake.
- **Dialog:** Avspasering eller Utbetaling, dato (også frem i tid), timer og minutter. Foreslår avspasering i dag på
  7 t 30 min, en vanlig arbeidsdag. Viser hva som blir igjen i banken.
- Tas det ut mer enn saldoen, vises et varsel i `stop` og knappen blir «Lagre likevel».

## Dagsoversikt og redigering

- Tidsknappen i loggen åpner et bunnark med dato, dagstotal og dagens økter (`16:00 – 17:30`, med ` +1` hvis
  økten slutter en senere dag). Hver økt kan redigeres eller slettes. Sletting må bekreftes.
- Redigering og manuell registrering bruker samme dialog med start, slutt og varighet. Manuell registrering
  har også et datofelt, begrenset til måneden som vises og frem til i dag.
- Like start- og sluttider kan ikke lagres.
- Slutt før start betyr neste dag. Da, og hvis økten overlapper en annen i samme måned, vises varselet i `stop`
  og knappen blir «Lagre likevel».

## Oppførsel og data

- Tidtakeren skal overleve at appen lukkes/drepes: lagre **starttidspunktet** (ikke en teller)
  og regn ut medgått tid fra klokka ved visning.
- STOPP lagrer en økt `(id, start: Instant, end: Instant)` i Room.
- En økts lengde regnes fra klokkeslettene som vises, uten sekunder, så 22:06 – 23:06 alltid er én time.
- Dagstotal = sum av øktene som **starter** den dagen (lokal tidssone). Månedstotal = sum av dagene.
- Saldo = alle økter minus alle uttak, uansett måned. Uttak trekkes fra med en gang, også når datoen er frem i tid.
  Loggen og månedstotalen viser bare opptjent overtid. Pågående økt telles først når den stoppes.
- Formater: tidtaker `HH:MM:SS`, alle andre tider `H t MM min`.
- CSV-eksport: brukeren velger hvor filen lagres (`overtid-ÅÅÅÅ-MM-DD.csv`). Kolonner `Dato;Start;Slutt;Minutter;Type`,
  semikolonseparert, øktene først og så uttakene. Type er `Overtid`, `Avspasering` eller `Utbetaling`. Uttak har tomme
  klokkeslett og negative minutter, så summen av kolonnen er saldoen. Pågående økt er ikke med.
- CSV-import: leser samme format, og eldre filer uten `Type`, og legger bare til, så ingenting endres eller slettes. Økter med samme start og
  slutt som en lagret økt hoppes over, og det samme gjelder like uttak. Er en rad ugyldig, importeres ingenting.
- Mens tidtakeren går vises et varsel slik systemets stoppeklokke gjør det: lydløst, teller opp selv og har en
  STOPP-knapp. Trykk åpner appen. Varselet kommer tilbake etter omstart.
- Android 14 og nyere lar brukeren sveipe bort varselet når telefonen er låst opp. Tidtakeren går videre, og
  varselet kommer tilbake neste gang appen åpnes.
