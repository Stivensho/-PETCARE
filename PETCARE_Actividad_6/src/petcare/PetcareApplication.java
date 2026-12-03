package petcare;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;

public class PetcareApplication {
    public static void main(String[] args) throws Exception {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        PetcareRepository repository = new InMemoryPetcareRepository();
        PetcareService service = new PetcareService(repository);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", new PetcareHttpHandler(service));
        server.setExecutor(null);
        server.start();
        System.out.println("PETCARE está disponible en http://localhost:" + port);
        System.out.println("Presione Ctrl+C para detener el servidor.");
    }
}
