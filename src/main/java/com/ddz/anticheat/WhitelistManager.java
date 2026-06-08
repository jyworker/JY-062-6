package com.ddz.anticheat;

import java.io.*;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class WhitelistManager {

    private final Set<String> whitelist = ConcurrentHashMap.newKeySet();
    private final String filePath;

    public WhitelistManager() {
        this.filePath = "whitelist.dat";
        loadFromFile();
    }

    public WhitelistManager(String filePath) {
        this.filePath = filePath;
        loadFromFile();
    }

    public boolean isWhitelisted(String playerId) {
        return whitelist.contains(playerId);
    }

    public void addToWhitelist(String playerId) {
        if (whitelist.add(playerId)) {
            saveToFile();
        }
    }

    public void removeFromWhitelist(String playerId) {
        if (whitelist.remove(playerId)) {
            saveToFile();
        }
    }

    public Set<String> getWhitelist() {
        return Collections.unmodifiableSet(whitelist);
    }

    public int size() {
        return whitelist.size();
    }

    private void loadFromFile() {
        File file = new File(filePath);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    whitelist.add(line);
                }
            }
            System.out.println("[AntiCheat] 已加载白名单, 共 " + whitelist.size() + " 个玩家");
        } catch (IOException e) {
            System.err.println("[AntiCheat] 加载白名单失败: " + e.getMessage());
        }
    }

    private void saveToFile() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("# Anti-Cheat Whitelist - one player ID per line");
            writer.newLine();
            for (String playerId : whitelist) {
                writer.write(playerId);
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("[AntiCheat] 保存白名单失败: " + e.getMessage());
        }
    }
}
