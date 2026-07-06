package app;

import com.google.gson.Gson;
import http.Request;
import http.response.HtmlResponse;
import http.response.RedirectResponse;
import http.response.Response;
import model.Database;
import model.Quote;

import java.io.*;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class QuoteController extends Controller {

    public QuoteController(Request request) {
        super(request);
    }

    @Override
    public Response doGet() {

        Quote qod = ucitajCitatDana();

        StringBuilder html = new StringBuilder();
        html.append("<html><head><title>Quotes Management</title>");

        html.append("<style>");
        html.append("body { font-family: 'Segoe UI', sans-serif; background-color: #f4f7f6; padding: 40px; }");
        html.append(".container { max-width: 600px; margin: auto; background: white; padding: 25px; border-radius: 12px; box-shadow: 0 4px 10px rgba(0,0,0,0.1); }");
        html.append("h2 { color: #2c3e50; border-bottom: 2px solid #3498db; padding-bottom: 8px; }");

        html.append(".qod-box { background: #eef7ff; border-left: 5px solid #3498db; padding: 15px; margin: 20px 0; border-radius: 4px; }");

        html.append("input { width: 100%; padding: 10px; margin: 8px 0; border: 1px solid #ddd; border-radius: 6px; box-sizing: border-box; }");
        html.append("button { background: #3498db; color: white; border: none; padding: 12px; width: 100%; border-radius: 6px; cursor: pointer; transition: 0.3s; }");
        html.append("button:hover { background: #2980b9; }");
        html.append(".quote-card { border: 1px solid #eee; padding: 10px; margin-top: 10px; border-radius: 6px; background: #fafafa; }");
        html.append("</style>");

        html.append("</head><body>");
        html.append("<div class='container'>");

        html.append("<h2>DODAJ NOVI CITAT</h2>");
        html.append("<form method='POST' action='/save-quote'>");
        html.append("<input name='author' type='text' placeholder='Ime autora...' required>");
        html.append("<input name='quote' type='text' placeholder='Tekst citata...' required>");
        html.append("<button type='submit'>Sacuvaj</button>");
        html.append("</form>");

        html.append("<h2>Citat dana</h2>");
        if (qod != null) {
            html.append("<div class='qod-box'>");
            html.append("<p style='font-size: 1.1em; margin-bottom: 5px;'>\"").append(qod.getQuote()).append("\"</p>");
            html.append("<small>— <b>").append(qod.getAuthor()).append("</b></small>");
            html.append("</div>");
        } else {
            html.append("<p>Citat nije pronadjen.</p>");
        }

        html.append("<h2>Moja biblioteka</h2>");
        if (Database.savedQuotes.isEmpty()) {
            html.append("<p style='color: #888;'>Biblioteka je prazna.</p>");
        } else {
            for (Quote q : Database.savedQuotes) {
                html.append("<div class='quote-card'>");
                html.append("<b>").append(q.getAuthor()).append("</b>: \"").append(q.getQuote()).append("\"");
                html.append("</div>");
            }
        }

        html.append("</div></body></html>");

        return new HtmlResponse(html.toString());
    }

    @Override
    public Response doPost() {
        try {
            String body = request.getBody();
            String[] params = body.split("&");
            String author = "";
            String quoteText = "";

            for (String param : params) {
                String[] pair = param.split("=");
                if (pair.length == 2) {
                    String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8.name());
                    String value = URLDecoder.decode(pair[1], StandardCharsets.UTF_8.name());

                    if (key.equals("author")) author = value;
                    if (key.equals("quote")) quoteText = value;
                }
            }

            if (!author.trim().isEmpty() && !quoteText.trim().isEmpty()) {
                Quote newQuote = new Quote(author, quoteText);

                Database.savedQuotes.add(newQuote);

                posaljiCitatNaServer(newQuote);
            }

        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }

        return new RedirectResponse("/quotes");
    }

    private Quote ucitajCitatDana() {
        try (Socket socket = new Socket("localhost", 8081);
             PrintWriter out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream())), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {

            out.print("GET / HTTP/1.1\r\nHost: localhost:8081\r\n\r\n");
            out.flush();

            String line;
            int contentLength = 0;
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.split(":")[1].trim());
                }
            }

            if (contentLength > 0) {
                char[] buffer = new char[contentLength];
                int charsRead = in.read(buffer, 0, contentLength);
                if (charsRead > 0) {
                    String jsonResponse = new String(buffer, 0, charsRead).trim();
                    return new Gson().fromJson(jsonResponse, Quote.class);
                }
            }
        } catch (Exception e) {
            System.err.println("Napomena: QOD eksterni servis nije dostupan.");
        }
        return null;
    }

    private void posaljiCitatNaServer(Quote q) {
        try (Socket socket = new Socket("localhost", 8081);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String json = new Gson().toJson(q);
            out.print("POST / HTTP/1.1\r\n");
            out.print("Content-Length: " + json.length() + "\r\n");
            out.print("\r\n");
            out.print(json);
            out.flush();
        } catch (IOException e) {
            System.err.println("Greška: QodServer nije dostupan za sinhronizaciju.");
        }
    }
}