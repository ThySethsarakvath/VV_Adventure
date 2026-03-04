package main;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.nio.file.Paths;

public class Config implements Configurable {

	GamePanel gp;

	public Config(GamePanel gp) {
		this.gp = gp;
	}

	/**
	 * Gets a reliable config file path that works on all OSes.
	 * On macOS, the working directory may not be where the JAR is located.
	 */
	private String getConfigPath() {
		try {
			// Try to get the path relative to the JAR/class location
			Path jarDir = Paths.get(
					getClass().getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
			return jarDir.resolve("config.txt").toString();
		} catch (Exception e) {
			// Fallback to current directory
			return "config.txt";
		}
	}

	public void saveConfig() {

		try {

			BufferedWriter bw = new BufferedWriter(new FileWriter(getConfigPath()));

			// FULL SCREEN
			if (gp.fullScreenOn) {
				bw.write("On");
			} else {
				bw.write("Off");
			}
			bw.newLine();

			// MUSIC VOLUME
			bw.write(String.valueOf(gp.music.volumeScale));
			bw.newLine();

			// SE VOLUME
			bw.write(String.valueOf(gp.se.volumeScale));
			bw.newLine();

			bw.close();

		} catch (IOException e) {
			e.printStackTrace();
		}

	}

	public void loadConfig() {

		try {
			File configFile = new File(getConfigPath());
			BufferedReader br;

			if (configFile.exists()) {
				br = new BufferedReader(new FileReader(configFile));
			} else {
				// Fallback: try loading from classpath
				InputStream is = getClass().getResourceAsStream("/config.txt");
				if (is == null) {
					// No config found, use defaults
					gp.fullScreenOn = false;
					gp.music.volumeScale = 3;
					gp.se.volumeScale = 3;
					return;
				}
				br = new BufferedReader(new InputStreamReader(is));
			}

			String s = br.readLine();

			// FULL SCREEN
			if (s != null && s.equals("On")) {
				gp.fullScreenOn = true;
			} else {
				gp.fullScreenOn = false;
			}

			// MUSIC VOLUME
			s = br.readLine();
			if (s != null)
				gp.music.volumeScale = Integer.parseInt(s.trim());

			// SE VOLUME
			s = br.readLine();
			if (s != null)
				gp.se.volumeScale = Integer.parseInt(s.trim());

			br.close();

		} catch (Exception e) {
			// Config load failed — use safe defaults
			gp.fullScreenOn = false;
			gp.music.volumeScale = 3;
			gp.se.volumeScale = 3;
		}

	}

}
