package com.cnc;

import com.cnc.web.WebServer;

public class App {
    public static void main(String[] args) throws Exception {
        int port = 8080;
        String username = "cnc";
        String password = "cnc";

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-p", "--port" -> port = Integer.parseInt(args[++i]);
                case "-u", "--user" -> username = args[++i];
                case "--password" -> password = args[++i];
                default -> {
                    System.err.println("Usage: cnc0 [-p port] [-u username] [--password password]");
                    System.exit(1);
                }
            }
        }

        WebServer server = new WebServer(port, username, password);
        server.start();
        System.out.println("CNC Controller running at http://0.0.0.0:" + port);
        System.out.println("Login with user: " + username);
    }
}
