import java.io.InputStream;
import java.net.URI;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final Map<String, Double> kurzList = new HashMap<>();
    private static final HttpClient client = HttpClient.newHttpClient();

    public static void main(String[] args) {
        if (nactiData()) {
            Scanner scanner = new Scanner(System.in);
            double castka;
            while (true) {
                System.out.print("Zadejte kód měny, kterou chcete převést nebo ‘konec‘ pro ukončení.\n");
                String kodMeny = scanner.nextLine().toUpperCase().trim();
                if (kodMeny.equals("KONEC"))
                    break;

                if (!kurzList.containsKey(kodMeny)) {
                    System.out.println("Neznámý měnový kód: " +kodMeny+ "\n");
                    continue;
                }

                System.out.print("Zadejte částku v CZK, kterou chcete převést:\n");
                if (scanner.hasNextDouble()) {
                    castka  = scanner.nextDouble();
                    scanner.nextLine();
                    if (castka <= 0) {
                        System.out.println("Částka musí být kladná. Zkuste to znovu.\n");
                        continue;
                    }
                }
                else {
                    System.out.println("Neplatný formát čísla. Zadejte prosím číslo.\n");
                    scanner.nextLine();
                    continue;
                }

                double vypocet = castka / kurzList.get(kodMeny);

                //vypíše výsledek a zaokrouhlí na 2 desetinná místa
                String prevod = String.format("%.2f CZK = %.2f %s%n", castka, vypocet, kodMeny);
                System.out.println(prevod);
                zapisHistorie(prevod);
            }
        } else
            System.out.println("Nepodařilo se načíst data.");
    }

    private static boolean nactiData() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.cnb.cz/cnbapi/exrates/daily?lang=CZ"))
                    .GET()
                    .build();
            HttpResponse<InputStream> response =
                    client.send(request, HttpResponse.BodyHandlers.ofInputStream());

            if (response.statusCode() != 200) {
                System.out.println("Nepodařilo se připojit na API.");
                return false;
            }
            prectiData(response.body());

        } catch (Exception e) {
            e.printStackTrace();
        }
        return !kurzList.isEmpty();
    }

    private static void prectiData(InputStream response){
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rates = mapper.readTree(response).get("rates");

            for (JsonNode kurz : rates) {
                kurzList.put(kurz.get("currencyCode").asText(),
                        kurz.get("rate").asDouble() / kurz.get("amount").asInt());
            }
        } catch (IOException e){
            e.printStackTrace();
        }
    }

    private static void zapisHistorie(String prevod){
        try (BufferedWriter writer = new BufferedWriter(new FileWriter("historie.txt", true))) {
            writer.write(prevod);
        } catch (IOException e) {
            System.out.println("Chyba při zápisu do souboru: " + e.getMessage());
        }
    }
}

