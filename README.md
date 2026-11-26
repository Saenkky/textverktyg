Slutprojekt i kursen *Prompt Engineering och generativ AI för utvecklare* på Nackademin, hösten 2026.

# Textverktyg

Ett litet Java-program som läser en textfil och låter en AI-modell sammanfatta den,
skriva om den på enkel svenska eller översätta den till engelska. Det passar dig som
snabbt vill bearbeta en text, eller som vill se hur ett Java-program använder ett
AI-API. Texten skickas till modellen `openai/gpt-oss-20b` hos Groq.

## Det här behöver du

- **Java 25.** IntelliJ kan ladda ner det åt dig (*File → Project Structure → SDK → Download JDK*).
- **IntelliJ IDEA.** Community-versionen räcker, och Maven ingår.
- **Ett gratis konto och en API-nyckel hos Groq.** Skapa dem på
  [console.groq.com](https://console.groq.com) under *API Keys*.

## Installation

1. Öppna projektmappen i IntelliJ (*File → Open*) och vänta tills biblioteken har laddats ner.
2. Kopiera `.env.example` till `.env` i projektets rotmapp och fyll i alla tre värdena,
   utan mellanslag runt `=` och utan citattecken:

   ```
   API_URL=https://api.groq.com/openai/v1/chat/completions
   API_KEY=din-nyckel-från-groq
   MODEL=openai/gpt-oss-20b
   ```

## Så kör du appen i IntelliJ

1. Lägg texten i en fil, till exempel `text.txt` i projektets rotmapp, sparad som UTF-8.
2. Kör `Main.java` en gång med den gröna pilen, så skapas en körkonfiguration.
3. Öppna *Run → Edit Configurations… → Main* och skriv kommando och fil i
   **Program arguments**, till exempel `summarize text.txt`.
4. Kontrollera att **Working directory** är projektets rotmapp. Där letar appen efter
   `.env` och textfilen.
5. Kör igen. Svaret visas i Run-fönstret.

## Kommandon

| Kommando | Vad det gör | Program arguments |
|---|---|---|
| `summarize` | Sammanfattar texten i högst tre meningar, på samma språk som texten. | `summarize text.txt` |
| `simplify` | Skriver om texten på enkel svenska med korta meningar. | `simplify text.txt` |
| `translate` | Översätter texten till engelska. Engelsk text lämnas oförändrad. | `translate text.txt` |

## Maskering av personuppgifter

Innan texten skickas byter appen ut mejladresser mot `[MEJL]` och svenska personnummer
mot `[PERSONNUMMER]`. Personnummer hittas i formaten `ÅÅMMDD-XXXX`, `ÅÅMMDDXXXX`,
`ÅÅÅÅMMDD-XXXX` och `ÅÅÅÅMMDDXXXX`. Appen skriver ut hur många uppgifter som
maskerades. Med `translate` blir markeringarna `[EMAIL]` och `[PERSONAL ID NUMBER]`.

Maskeringen hittar **inte** allt, till exempel:

- namn, adresser och telefonnummer
- personnummer med mellanslag eller `+`, och samordningsnummer
- omskrivna mejladresser som `anna at exempel.se`

Den kan också maskera i onödan. Ett telefonnummer som `0701234567` ser ut som ett
personnummer.

## Begränsningar

- **Högst 4000 tecken.** Längre texter stoppas innan något skickas.
- **Svaren kommer från en AI och kan vara fel.** Kontrollera viktiga uppgifter själv.
- **Skicka inte in personuppgifter.** Texten skickas till Groq, och maskeringen fångar
  inte allt.
- Texten behandlas som data och inte som instruktioner, och `</text>` tas bort innan
  den skickas. Det minskar risken för promptinjektion, men inget skydd är helt säkert.

Om något går fel, till exempel en fil som saknas, fel nyckel eller ett nätverksfel,
visar appen ett kort meddelande på svenska om vad du kan göra. Om Groq svarar att det
kommer för många frågor försöker appen igen, högst tre gånger.

## Säkerhet

- **`.env` innehåller din API-nyckel och får aldrig delas eller checkas in i Git.**
  Den står i `.gitignore`. Visa den inte heller i skärmbilder.
- Om nyckeln har läckt, ta bort den under *API Keys* på
  [console.groq.com](https://console.groq.com) och skapa en ny. Det räcker inte att
  ta bort den ur `.env`.
- Det är `.env.example`, med tomma värden, som ska finnas i Git.