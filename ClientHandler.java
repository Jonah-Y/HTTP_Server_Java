import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.zip.GZIPOutputStream;

public class ClientHandler implements Runnable {
    private Socket clientSocket;
    private Request httpRequest;
    private StringBuilder response = new StringBuilder("HTTP/1.1 200 OK\r\n");
    private String directory;
    private boolean verbose;

    public ClientHandler(Socket clientSocket, String filesDirectory) {
        this(clientSocket, filesDirectory, false);
    }
    public ClientHandler(Socket clientSocket, String filesDirectory, boolean verbose) {
        this.clientSocket = clientSocket;
        directory = filesDirectory;
        this.verbose = verbose;
    }

    @Override
    public void run() {
        try {
            httpRequest = new Request(clientSocket, verbose);
            String endpoint = httpRequest.getEndpoint();

            if (endpoint.startsWith("/echo/")) {
                String encoding = httpRequest.getHeaderValue("Accept-Encoding").toLowerCase();
                if (encoding != null && encoding.contains("gzip")) {
                    ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
                    byte[] compressedBody;
                    try (GZIPOutputStream gzipStream = new GZIPOutputStream(byteStream)) {
                        //gzipStream.write(endpoint.substring(6).getBytes(StandardCharsets.UTF_8));
                        gzipStream.write("<html><body><h1>Hello, GZIP!</h1></body></html>".getBytes());
                        compressedBody = byteStream.toByteArray();
                        response.append("Content-Type: text/plain\r\nContent-Encoding: gzip\r\n"
                                        + "Content-Length: " + compressedBody.length + "\r\n\r\n");
                        
                        System.out.println(endpoint.substring(6));
                        System.out.println("<html><body><h1>Hello, GZIP!</h1></body></html>");
                        System.out.println(compressedBody.toString());

                        clientSocket.getOutputStream().write(response.toString().getBytes());
                        clientSocket.getOutputStream().write(compressedBody);
                        clientSocket.getOutputStream().flush();
                    } catch (IOException e) {
                        System.out.println("Error with gzip compression " + e.getMessage());
                        response.append("Content-Type: text/plain\r\nContent-Length: " + (endpoint.length() -6)
                                        + "\r\n\r\n" + endpoint.substring(6));
                        clientSocket.getOutputStream().write(response.toString().getBytes());
                    }
                } else {
                    response.append("Content-Type: text/plain\r\nContent-Length: " + (endpoint.length() -6)
                                    + "\r\n\r\n" + endpoint.substring(6));
                    clientSocket.getOutputStream().write(response.toString().getBytes());
                }
            }
            else if (endpoint.startsWith("/user-agent")) {
                String userAgent = httpRequest.getHeaderValue("User-Agent");
                response.append("Content-Type: text/plain\r\nContent-Length: " + userAgent.length()
                                + "\r\n\r\n" + userAgent);
                clientSocket.getOutputStream().write(response.toString().getBytes());
            }
            else if (endpoint.startsWith("/files/")) {
                switch (httpRequest.getRequestType()) {
                    case ("GET"):
                        filesGET(endpoint); break;
                    case ("POST"):
                        filesPOST(endpoint); break;
                    default:
                        clientSocket.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes());
                        break;
                }
            }
            else if (endpoint.equals("/")) {
                clientSocket.getOutputStream().write("HTTP/1.1 200 OK\r\n\r\n".getBytes());
            }
            else {
                clientSocket.getOutputStream().write("HTTP/1.1 404 Not Found\r\n\r\n".getBytes());
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            try {
                clientSocket.close();
                if (verbose) System.out.println("client closed");
            } catch (IOException e) {e.printStackTrace();}
        }
    }

    private void filesGET(String endpoint) throws IOException {
        assert endpoint.startsWith("/files/");
        File file = new File(directory, endpoint.substring(7));

        if (!file.exists()) {
            clientSocket.getOutputStream().write("HTTP/1.1 404 File Not Found\r\n\r\n".getBytes());
            System.out.println("File not found at " + file.getAbsolutePath());
            return;
        }

        StringBuilder fileContent = new StringBuilder();
        try (BufferedReader inFile = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = inFile.readLine()) != null) {
                fileContent.append(line + "\n");
            }
        response.append("Content-Type: application/octet-stream\r\nContent-Length: " + fileContent.length()
                        + "\r\n\r\n" + fileContent);
        clientSocket.getOutputStream().write(response.toString().getBytes());
        } catch (IOException e) {
            System.out.println("Error reading file " + file.getAbsolutePath());
            e.printStackTrace();
        }
    }

    private void filesPOST(String endpoint) throws IOException {
        assert endpoint.startsWith("/files/");
        File file = new File(directory, endpoint.substring(7));
        PrintWriter pw = new PrintWriter(file);
        pw.println(httpRequest.getBody());
        pw.close();

        System.out.println("Wrote body of POST request to " + file.getAbsolutePath());
        clientSocket.getOutputStream().write("HTTP/1.1 201 Created\r\n\r\n".getBytes());
    }
}
