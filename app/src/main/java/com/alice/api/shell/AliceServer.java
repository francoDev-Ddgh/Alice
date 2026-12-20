package com.alice.api.shell;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.io.FileReader;
import java.io.IOException;

/**
 * Servidor que corre con privilegios shell. Se lanza desde la PC:
 *   adb shell 'CLASSPATH=$(pm path com.alice.api | head -1 | cut -d: -f2) setsid app_process / --nice-name=alice_server com.alice.api.shell.AliceServer </dev/null >/dev/null 2>&1 &'
 *
 * Solo acepta conexiones desde 127.0.0.1 de procesos cuyo uid sea el de la app.
 */
public final class AliceServer {

    static final int PORT = 47391;
    static final String PACKAGE = "com.alice.api";

    public static void main(String[] args) throws Exception {
        int expectedUid = readPackageUid(PACKAGE);
        if (expectedUid < 0) {
            System.err.println("alice_server: no encuentro el uid de " + PACKAGE);
            return;
        }
        ServerSocket server = new ServerSocket(PORT, 8, InetAddress.getByName("127.0.0.1"));
        while (true) {
            Socket client = server.accept();
            new Thread(() -> handle(client, expectedUid)).start();
        }
    }

    private static void handle(Socket client, int expectedUid) {
        try (Socket c = client) {
            c.setSoTimeout(5000);
            int uid = uidOfClientPort(c.getPort());
            if (uid != expectedUid) {
                return; // no es la app de Alice: se cierra sin responder
            }
            BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
            BufferedWriter out = new BufferedWriter(new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8));
            String line = in.readLine();
            if ("ping".equals(line)) {
                out.write("pong uid=" + android.os.Process.myUid() + "\n");
                out.flush();
            }
        } catch (Exception ignored) {
        }
    }

    /** uid de la app según /data/system/packages.list (legible desde shell). */
    static int readPackageUid(String pkg) {
        try (BufferedReader r = new BufferedReader(new FileReader("/data/system/packages.list"))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] parts = line.split(" ");
                if (parts.length > 1 && parts[0].equals(pkg)) {
                    return Integer.parseInt(parts[1]);
                }
            }
        } catch (IOException | NumberFormatException ignored) {
        }
        return -1;
    }

    /**
     * Busca en /proc/net/tcp y tcp6 el socket local que usa el puerto remoto del cliente
     * y devuelve su uid. Así se sabe quién abrió la conexión.
     */
    static int uidOfClientPort(int clientPort) {
        int uid = -1;
        for (String f : new String[] {"/proc/net/tcp", "/proc/net/tcp6"}) {
            try (BufferedReader r = new BufferedReader(new FileReader(f))) {
                String line = r.readLine(); // cabecera
                while ((line = r.readLine()) != null) {
                    String[] p = line.trim().split("\\s+");
                    if (p.length < 8) continue;
                    String local = p[1];
                    int port = Integer.parseInt(local.substring(local.indexOf(':') + 1), 16);
                    if (port == clientPort) {
                        return Integer.parseInt(p[7]);
                    }
                }
            } catch (IOException | NumberFormatException ignored) {
            }
        }
        return uid;
    }
}
