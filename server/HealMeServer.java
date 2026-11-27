import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;

import java.nio.charset.StandardCharsets;
 
public class HealMeServer {

    // we use throws Exception in case the server failed (port 8080 get busy for example) 

    public static void main(String[] args) throws Exception {

        HttpServer server = HttpServer.create(

            // there is many ports but we choose 8080 .. we need it for the link late as well

            new InetSocketAddress(8080), 0 );

        // if someone open the link run the code in ()...

        server.createContext("/", exchange -> {

            String message = "Heal_Me server is running fine";

            byte[] response = message.getBytes(StandardCharsets.UTF_8);

        //200 is not random nmuber it is one of the HTTP status means the request was successful "OK"

            exchange.sendResponseHeaders(200, response.length);

            //we use try here so it can close automatically 

            try (var output = exchange.getResponseBody()) {

                output.write(response);

            }

        });
 
        server.start();

        System.out.println("Heal Me server started on port 8080");

    }

}
 
