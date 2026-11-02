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
| Dato-overskrift | 26 sp | 500 | |
| Månedsnavn (logg) | 24 sp | 500 | |
| Månedstotal | 20 sp | 500 | accent, tnum |
| Brødtekst / status | 15 sp | 400 | |
| Overline («OVERTID», kolonnetitler) | 12–13 sp | 400 | UPPERCASE, letterSpacing 0.12–0.14em, muted |
| Fane-etiketter | 13 sp | 500 | |

## Navigasjon

Material 3 `NavigationBar` med to faner, bakgrunn `navBackground`, 1 dp `outline` over:
1. **Tidtaker** – klokke/stoppeklokke-ikon
2. **Logg** – kalender-ikon

Aktiv fane: ikon og tekst i `accent`, indikatorpille 64×32 dp i `accentContainer`.
Inaktiv: `muted`. Strek-ikoner (outlined), 22 dp.

## Skjerm 1 – Tidtaker

Vertikal layout, `background`:
- **Header** (padding topp 56 dp, sider 28 dp): «OVERTID» (overline), under den dagens dato,
  f.eks. «Mandag 2. november».
- **Midt (sentrert, 56 dp mellomrom mellom blokkene):**
  1. Tidtaker `HH:MM:SS`. Farge `clockIdle` når stoppet (viser 00:00:00), `onBackground` når den går.
     Under: statuslinje 15 sp muted – «Ikke i gang» eller «Registrerer siden 21:24».
  2. **Stor rund knapp, 232 dp.**
     - Stoppet: fylt `accent`, tekst «START» i `onAccent`, 10 dp ring i `accentHalo` rundt.
     - Går: transparent fyll, 6 dp innvendig kant i `stop`, tekst «STOPP» i `stop`.
     - Samme knapp starter og stopper.
  3. «Registrert i dag **1t 30m**» – 15 sp `subtle`, verdien i `onBackground`. Inkluderer pågående økt live.

## Skjerm 2 – Logg

- **Header** (padding 48/20/16 dp, 1 dp `outline` under):
  - Rad: ‹-knapp, månedsnavn (24 sp) med år under (13 sp muted), ›-knapp.
    Pilknappene er 44 dp sirkler, `surface` med 1 dp `outline`.
    contentDescription «Forrige måned» / «Neste måned».
  - Kort (`surface`, radius 14 dp, padding 12×16): venstre «Totalt · N dager» (muted),
    høyre månedstotal `H:MM` i `accent`.
- **Liste** (scroller, sidepadding 20 dp):
  - Kolonnetitler: «DAG» | (tom) | «TIMER» (høyrejustert).
  - Én rad per dag i måneden, 40 dp høy, 1 dp `divider` under.
    Kolonner: dagnummer `01`–`31` (44 dp, tnum) | ukedag `Man Tir Ons Tor Fre Lør Søn` (56 dp, muted, 14 sp) | timer høyrejustert `H:MM` (tnum).
  - Helgedager: dagnummer i `muted`.
  - **Dager uten registrering: tom celle** (raden vises, men ingen verdi).
- Starter på inneværende måned.

## Oppførsel og data

- Tidtakeren skal overleve at appen lukkes/drepes: lagre **starttidspunktet** (ikke en teller)
  og regn ut medgått tid fra klokka ved visning.
- STOPP lagrer en økt `(id, start: Instant, end: Instant)` i Room.
- Dagstotal = sum av øktene som **starter** den dagen (lokal tidssone). Månedstotal = sum av dagene.
- Formater: tidtaker `HH:MM:SS`, logg/total `H:MM`, «Registrert i dag» `Xt YYm`.
- Valgfritt senere: varsel (foreground notification) mens tidtakeren går; redigere/slette økter.
