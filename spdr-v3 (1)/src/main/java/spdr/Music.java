package spdr;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.*;

/** Conversa com o app do Spotify pelos controles de mídia do próprio Windows. */
public class Music {
    public static volatile String title = "", artist = "";
    public static volatile int pos, dur;
    public static volatile boolean playing;
    private static final LinkedBlockingQueue<String> QUEUE = new LinkedBlockingQueue<>(20);
    private static Thread thread;

    private static final String SCRIPT = """
        [Console]::OutputEncoding = [Text.Encoding]::UTF8
        Add-Type -AssemblyName System.Runtime.WindowsRuntime
        $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
        function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }
        $M = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
        $P = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
        $mgr = Await ($M::RequestAsync()) $M
        while ($null -ne ($cmd = [Console]::In.ReadLine())) {
          $line = ""
          try {
            $s = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
            if ($s) {
              if ($cmd -eq 'toggle') { Await ($s.TryTogglePlayPauseAsync()) ([bool]) | Out-Null }
              if ($cmd -eq 'next') { Await ($s.TrySkipNextAsync()) ([bool]) | Out-Null }
              if ($cmd -eq 'prev') { Await ($s.TrySkipPreviousAsync()) ([bool]) | Out-Null }
              if ($cmd -like 'seek *') { Await ($s.TryChangePlaybackPositionAsync([long]$cmd.Substring(5) * 10000000)) ([bool]) | Out-Null }
              $p = Await ($s.TryGetMediaPropertiesAsync()) $P
              $t = $s.GetTimelineProperties()
              $on = [string]$s.GetPlaybackInfo().PlaybackStatus -eq 'Playing'
              $pos = $t.Position.TotalSeconds
              if ($on) { $pos += ([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalSeconds }
              $end = $t.EndTime.TotalSeconds
              $line = "{0}`t{1}`t{2}`t{3}`t{4}" -f $p.Title, $p.Artist, [int][Math]::Min($pos, $end), [int]$end, [int]$on
            }
          } catch {}
          [Console]::Out.WriteLine($line)
        }
        """;

    public static void send(String cmd) { QUEUE.offer(cmd); }

    public static void tick() {
        if (!Config.flag("spotify", false) || (thread != null && thread.isAlive())
                || !System.getProperty("os.name").startsWith("Windows")) return;
        thread = new Thread(Music::run, "spdr-spotify");
        thread.setDaemon(true);
        thread.start();
    }

    private static void run() {
        Process proc = null;
        try {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("spdr-spotify.ps1");
            Files.writeString(file, SCRIPT);
            proc = new ProcessBuilder("powershell", "-NoProfile", "-ExecutionPolicy", "Bypass", "-File",
                    file.toString()).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            var in = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));
            var out = new PrintWriter(proc.getOutputStream(), true);
            while (Config.flag("spotify", false)) {
                String cmd = QUEUE.poll(1, TimeUnit.SECONDS);
                out.println(cmd == null ? "get" : cmd);
                String line = in.readLine();
                if (line == null) break;
                String[] d = line.split("\t", -1);
                if (d.length < 5) { title = ""; continue; }
                title = d[0];
                artist = d[1];
                pos = Integer.parseInt(d[2]);
                dur = Integer.parseInt(d[3]);
                playing = d[4].equals("1");
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (proc != null) proc.destroy();
            title = "";
            // evita reabrir sem parar se o PowerShell falhar
            try { Thread.sleep(5000); } catch (InterruptedException ignored) { }
        }
    }

    public static String time(int s) { return String.format("%d:%02d", s / 60, s % 60); }
}
