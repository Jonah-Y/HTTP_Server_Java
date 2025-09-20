import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


// nc -vz 127.0.0.1 6969  tests connection to port 6969 that its waiting for when server is running
// curl -v http://localhost:6969  to test connection that recieves response -i prints response u recieve
// curl -v http://localhost:6969/echo/something		to test that it echos back "something" in response body
// curl -i http://localhost:6969/files/foo		to test recieving a file from server
// curl -v -H "Accept-Encoding: gzip" http://localhost:6969/echo/abc | hexdump -C
//		to test gzip compression in the response or test with browser and url
//		(need to fix this part)
// curl -v --data "12345" -H "Content-Type: application/octet-stream" http://localhost:6969/files/file_123
//		use for a POST request

public class Main {
	private static final int SERVER_PORT = 6969;
	private static final int MAX_THREADS = 10;
	private static String directory;
	private static ServerSocket serverSocket;
	private static final CopyOnWriteArrayList<Socket> clientSocketList = new CopyOnWriteArrayList<>();

	public static void main(String[] args) {
		if (args.length >1 && args[0].equals("--directory"))
			directory = System.getProperty("user.dir") + args[1];
		Runtime.getRuntime().addShutdownHook(new Thread(Main::shutdownCleanup));
    	System.out.println("Press ctrl+c to stop.");
 
    	try {
			serverSocket = new ServerSocket(SERVER_PORT);
			System.out.println("Server started on port " + SERVER_PORT);
			serverSocket.setReuseAddress(true);
      
			ExecutorService threadPool = Executors.newFixedThreadPool(MAX_THREADS);
      
			while (true) {
				Socket clientSocket = serverSocket.accept(); // Wait for connection from client.
					System.out.println("accepted new connection");
				clientSocketList.add(clientSocket);
				threadPool.execute(new ClientHandler(clientSocket, directory, true));
			}

       
		} catch (IOException e) {
			System.out.println("IOException: " + e.getMessage());
			e.printStackTrace();
		}

	}

	private static void shutdownCleanup() {
		System.out.println("Shutting down server...");

		try {
			// Close all client sockets
			for (Socket clientSocket : clientSocketList) {
				clientSocket.close();
			}
			clientSocketList.clear();
			System.out.println("Closed all client sockets.");

			// Close server socket
			if (serverSocket != null && !serverSocket.isClosed()) {
				serverSocket.close();
				System.out.println("Server socket closed.");
			}
		} catch (IOException e) {
			e.printStackTrace();
		}
	}
}
