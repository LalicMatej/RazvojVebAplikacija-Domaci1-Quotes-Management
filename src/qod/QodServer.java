package qod;

import com.google.gson.Gson;
import http.response.JsonResponse;
import model.Database;
import model.Quote;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class QodServer {
    public static final int TCP_PORT = 8081;

    public static void main(String[] args) {
        try (ServerSocket ss = new ServerSocket(TCP_PORT)) {
            System.out.println("Pomoćni servis (QOD) pokrenut na portu " + TCP_PORT);
            while (true) {
                Socket sock = ss.accept();
                handleRequest(sock);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void handleRequest(Socket socket) {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {

            String requestLine = in.readLine();
            if (requestLine == null) return;

            String method = requestLine.split(" ")[0];


            int contentLength = 0;
            String line;
            while (!(line = in.readLine()).isEmpty()) {
                if (line.toLowerCase().startsWith("content-length:")) {
                    contentLength = Integer.parseInt(line.split(":")[1].trim());
                }
            }

            if (method.equals("POST")) {

                char[] buffer = new char[contentLength];
                in.read(buffer, 0, contentLength);
                String json = new String(buffer);
                Quote newQuote = new Gson().fromJson(json, Quote.class);

                Database.savedQuotes.add(newQuote);
                System.out.println("QodServer primio i sačuvao: " + newQuote.getAuthor());

            } else {

                if (!Database.savedQuotes.isEmpty()) {
                    Quote randomQuote = Database.savedQuotes.get(new Random().nextInt(Database.savedQuotes.size()));
                    String json = new Gson().toJson(randomQuote);
                    out.print(new JsonResponse(json).getResponseString());
                }
            }
            out.flush();
        } catch (Exception e) { e.printStackTrace(); }
    }
}