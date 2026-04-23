
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;

public class KnockKnockServer {

    static void main(String[] args) throws IOException {

        int portNumber = Integer.parseInt(args[0]);
        System.out.println("Listening on port " + portNumber + " ...");
        // bind to the port, no connection yet, just listening
        try (ServerSocket serverSocket = new ServerSocket(portNumber)) {
            // Listen for new clients forever
            while (true) {
                // accept() blocks here until a client connects, then returns a Socket
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client connected!");
                // hand the socket to a new thread, main loop is free immediately
                KnockKnock kk = new KnockKnock(clientSocket);
                Thread t = new Thread(kk);
                t.start();
            }
        }
    }

    private static String BYE = "Bye.";

    private enum State {
        WAITING,
        SENT_KNOCK_KNOCK,
        SENT_CLUE,
        ANOTHER
    }

    private static String[] clues =
            { "Turnip",
                    "Little Old Lady",
                    "Atch", "Who", "Who" };
    private static String[] answers =
            { "Turnip the heat, it's cold in here!",
                    "I didn't know you could yodel!",
                    "Bless you!",
                    "Is there an owl in here?",
                    "Is there an echo in here?" };

    public static class KnockKnock implements Runnable {
        private final Socket clientSocket;
        private PrintWriter out;
        private BufferedReader in;

        private State state = State.WAITING;
        private int currentJoke = 0;

        public KnockKnock(Socket clientSocket)
                throws IOException {
            this.clientSocket = clientSocket;
            out = new PrintWriter(clientSocket.getOutputStream(), true);
            in = new BufferedReader(
                    new InputStreamReader(
                            clientSocket.getInputStream()));
        }

        public void run() {
            String inputLine = null;                  // server speaks first
            String outputLine;

            do {
                outputLine = processInput(inputLine); // state machine produces response
                out.println(outputLine);              // send response to client
                if(outputLine.equals(BYE)) {
                    break;                            // conversation over, exit loop
                }
                try {
                    inputLine = in.readLine();        // wait for client's reply
                } catch (IOException ex) {
                    inputLine = null;
                }
            } while(inputLine != null);               // null means client disconnected
        }

        private String processInput(String input) {
            String output = null;
            switch (state) {
                case WAITING: // initial state: start the joke
                    output = "Knock! Knock!";
                    state = State.SENT_KNOCK_KNOCK;
                    break;
                case SENT_KNOCK_KNOCK: // waiting for "Who's there?"
                    if(input.equalsIgnoreCase("Who's there?")) {
                        output = clues[currentJoke];
                        state = State.SENT_CLUE;
                    } else {
                        output =
                                "You're supposed to say \"Who's there?\"! " +
                                        "Try again. Knock! Knock!";
                    }
                    break;
                case SENT_CLUE: // waiting for "clue who?"
                    if(input.equalsIgnoreCase(clues[currentJoke] + " who?")) {
                        output = answers[currentJoke] +
                                " Want another? (y/n)";
                        state = State.ANOTHER;
                    } else {
                        output = "You're supposed to say \"" +
                                clues[currentJoke] + " who?\"! " +
                                "Try again. Knock! Knock!";
                        state = State.SENT_KNOCK_KNOCK;
                    }
                    break;
                case ANOTHER: // waiting for "y" or "n"
                    if(input.equalsIgnoreCase("y")) {
                        output = "Knock! Knock!";
                        currentJoke = (currentJoke + 1) % clues.length;
                        state = State.SENT_KNOCK_KNOCK;
                    } else {
                        output = BYE;
                        state = State.WAITING;
                    }
                    break;
            }
            return output;
        }
    }
}
