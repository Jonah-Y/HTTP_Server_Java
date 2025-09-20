import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class Request {
    private String startLine, requestType, endpoint, protocol, body;
    private Map<String, String> headers;
    private boolean verbose = false;

    public Request() {
        startLine = requestType = endpoint = protocol = body = "";
        headers = new HashMap<>();
        verbose = false;
    }

    public Request(Socket clientSocket) {
        this(clientSocket, false);
    }

    public Request(Socket clientSocket, boolean verbose) {
        this.verbose = verbose;
        startLine = requestType = endpoint = protocol = body = "";
        headers = new HashMap<>();

        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
        
            startLine = in.readLine();
            String[] startArray = startLine.split(" ");
            requestType = startArray[0];
            endpoint = startArray[1];
            protocol = startArray[2];
            if (verbose) System.out.println(startLine);

            String header;
            int contentLength = 0;
            while ((header = in.readLine()) != null && !header.isEmpty()) {
                if (verbose) System.out.println(header);
                if (header.startsWith("Content-Length:")) {
                    contentLength = Integer.parseInt(header.substring(header.indexOf(":")+1).trim());
                }
                headers.put(header.substring(0, header.indexOf(":")), 
                            header.substring(header.indexOf(":")+1).trim());
            }

            if (contentLength > 0) {
                char[] bodyBuffer = new char[contentLength];
                in.read(bodyBuffer, 0, contentLength);
                body = new String(bodyBuffer);
                if (verbose) System.out.println("\n" + body);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return;
        }
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((startLine == null) ? 0 : startLine.hashCode());
        result = prime * result + ((body == null) ? 0 : body.hashCode());
        result = prime * result + ((headers == null) ? 0 : headers.hashCode());
        return result;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        Request other = (Request) obj;
        if (startLine == null) {
            if (other.startLine != null)
                return false;
        } else if (!startLine.equals(other.startLine))
            return false;
        if (body == null) {
            if (other.body != null)
                return false;
        } else if (!body.equals(other.body))
            return false;
        if (headers == null) {
            if (other.headers != null)
                return false;
        } else if (!headers.equals(other.headers))
            return false;
        return true;
    }

    @Override
    public String toString() {
        return startLine + "\n" + headers.toString().replace("=",": ").replace(", ","\n").replace("{","").replace("}","") + "\n" + body;
    }

    public String getStartLine() {
        return startLine;
    }

    public String getBody() {
        return body;
    }

    public String getHeaderValue(String header) {
        return headers.get(header);
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getProtocol() {
        return protocol;
    }
    public String getRequestType() {
        return requestType;
    }
}
