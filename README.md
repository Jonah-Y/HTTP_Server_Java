HTTP Server in Java

nc -vz 127.0.0.1 6969  tests connection to port 6969 that its waiting for when server is running

curl -v http://localhost:6969  to test connection that recieves response -i prints response u recieve

curl -v http://localhost:6969/echo/something		to test that it echos back "something" in response body

curl -i http://localhost:6969/files/foo		to test recieving a file from server

curl -v -H "Accept-Encoding: gzip" http://localhost:6969/echo/abc | hexdump -C
    to test gzip compression in the response or test with browser and url
    (need to fix this part)

curl -v --data "12345" -H "Content-Type: application/octet-stream" http://localhost:6969/files/file_123
use for a POST request
