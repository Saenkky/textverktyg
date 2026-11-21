# Textverktyg

Textverktyg är ett litet program i Java som läser en textfil och låter en AI-modell
sammanfatta den, skriva om den på enkel svenska eller översätta den till engelska.
Svaret skrivs ut direkt i IntelliJ.

Programmet passar dig som vill korta ner eller förenkla en text snabbt, och dig som
vill se hur ett Java-program kan prata med en språkmodell via ett API.

Texten skickas till modellen `openai/gpt-oss-20b` hos Groq.

## Det här behöver du

- **Java 25.** Om du saknar Java kan IntelliJ ladda ner det åt dig
  (*File → Project Structure → SDK → Download JDK*).
- **IntelliJ IDEA.** Community-versionen räcker. Maven ingår, så du behöver inte
  installera det separat.
- **Ett gratis konto hos Groq** och en **API-nyckel**. Skapa kontot på
  [console.groq.com](https://console.groq.com) och skapa sedan en nyckel under *API Keys*.

## Installation

1. Öppna projektmappen i IntelliJ (*File → Open*). Vänta tills IntelliJ har laddat
   ner biblioteken som står i `pom.xml`.
2. Kopiera `.env.example` till en ny fil som heter `.env` i samma mapp (projektets
   rotmapp, bredvid `pom.xml`).
3. Fyll i alla tre värdena i `.env`:

   ```
   API_URL=https://api.groq.com/openai/v1/chat/completions
   API_KEY=din-nyckel-från-groq
   MODEL=openai/gpt-oss-20b
   ```

   Skriv inga mellanslag runt `=` och inga citattecken runt värdena.

## Så kör du appen i IntelliJ

1. Lägg texten du vill bearbeta i en fil, till exempel `text.txt` i projektets
   rotmapp. Spara filen som UTF-8 (det gör IntelliJ som standard).
2. Öppna `Main.java` och kör den en gång med den gröna pilen. Då skapas en
   körkonfiguration.
3. Välj *Run → Edit Configurations… → Main*.
4. Skriv kommandot och filnamnet i fältet **Program arguments**, till exempel:

   ```
   summarize text.txt
   ```

5. Kontrollera att **Working directory** är projektets rotmapp. Det är där appen
   letar efter `.env` och textfilen.
6. Kör igen. Svaret visas i Run-fönstret.

För att byta kommando eller fil ändrar du Program arguments och kör igen.

## Kommandon

| Kommando | Vad det gör | Exempel på Program arguments |
|---|---|---|
| `summarize` | Sammanfattar texten i högst tre meningar, på samma språk som texten. | `summarize text.txt` |
| `simplify` | Skriver om texten på enkel svenska med korta meningar och vanliga ord. | `simplify text.txt` |
| `translate` | Översätter texten till engelska. En text som redan är på engelska lämnas oförändrad. | `translate text.txt` |

## Om något går fel

Appen visar ett kort felmeddelande på svenska om vad som har hänt och vad du kan
göra. Det gäller till exempel om filen saknas eller är tom, om ett värde saknas i
`.env`, om API-nyckeln är fel, om modellen eller adressen inte finns, om servern
inte går att nå eller om modellen inte svarar i tid.

Om Groq svarar att du har skickat för många frågor väntar appen några sekunder och
försöker igen, högst tre gånger.

## Begränsningar

- **Högst 4000 tecken.** Längre texter stoppas innan något skickas. Mellanslag och
  radbrytningar räknas också.
- **Svaren kommer från en AI och kan vara fel.** Kontrollera viktiga uppgifter själv.
  Appen påminner om det efter varje svar.
- **Skicka inte in personuppgifter eller känslig information.** Texten skickas över
  internet till Groq för att bearbetas.
- Appen behandlar texten som data och inte som instruktioner. Om texten innehåller
  `</text>` tas det bort innan den skickas. Det minskar risken att texten styr
  modellen, men inget skydd mot sådant är helt säkert.

## Säkerhet

- Filen `.env` innehåller din API-nyckel. **Den får aldrig delas eller checkas in i Git.**
  Den står i `.gitignore`, så Git ignorerar den.
- Visa inte nyckeln i skärmbilder, chattar eller inklistrad kod.
- Om nyckeln ändå har läckt, ta bort den under *API Keys* på
  [console.groq.com](https://console.groq.com) och skapa en ny. Det räcker inte att ta
  bort den ur `.env`.
- `.env.example` innehåller bara variabelnamnen med tomma värden. Den filen är det
  som ska finnas i Git.

## Projektets filer

| Fil | Innehåll |
|---|---|
| `src/main/java/se/fredriksandberg/Main.java` | Läser kommandot och filen, innehåller systemprompterna och skriver ut svaret |
| `src/main/java/se/fredriksandberg/ModelClient.java` | Skickar texten till Groq (metoden `askModel`) och hanterar fel från servern |
| `src/main/java/se/fredriksandberg/Config.java` | Läser `API_URL`, `API_KEY` och `MODEL` från `.env` |
| `src/main/java/se/fredriksandberg/AppException.java` | Fel som visas som ett vanligt meddelande, utan stack trace |
| `.env.example` | Mall för `.env` |
| `pom.xml` | Maven-inställningar och bibliotek (Jackson och dotenv-java) |