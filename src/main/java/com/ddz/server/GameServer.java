package com.ddz.server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GameServer {
    private static final int PORT = 12345;
    private static final int MAX_THREADS = 10;

    public void start() {
        ExecutorService threadPool = Executors.newFixedThreadPool(MAX_THREADS);
        GameRoom gameRoom = new GameRoom();

        Thread adminThread = new Thread(() -> {
            BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in));
            System.out.println("[管理控制台] 可用命令: flagged | report <玩家ID> | whitelist add|remove|list <玩家ID> | review <玩家ID> approve|reject|whitelist");
            try {
                String line;
                while ((line = consoleReader.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        gameRoom.handleAdminCommand(line.trim());
                    }
                }
            } catch (IOException e) {
                System.err.println("[管理控制台] 读取失败: " + e.getMessage());
            }
        });
        adminThread.setDaemon(true);
        adminThread.start();

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("斗地主服务器已启动，在端口 " + PORT + " 上等待玩家连接...");

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("新玩家连接: " + clientSocket.getRemoteSocketAddress());
                threadPool.execute(new ClientHandler(clientSocket, gameRoom));
            }
        } catch (IOException e) {
            System.err.println("服务器启动失败: " + e.getMessage());
            e.printStackTrace();
        } finally {
            threadPool.shutdown();
        }
    }
}
