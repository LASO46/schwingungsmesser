# Schwingungsmesser

Web-App, die die Bewegungssensoren eines iPhones oder Android-Handys als Schwingungsmessgerät nutzt.

**Im Browser öffnen:** https://laso46.github.io/schwingungsmesser/

**Android-App:** [schwingungsmesser.apk herunterladen](https://github.com/LASO46/schwingungsmesser/releases/latest/download/schwingungsmesser.apk)

Die Android-App nutzt dieselbe Oberfläche, liest die Sensoren aber direkt über den Android-SensorManager aus: mit den echten Messzeitpunkten des Sensors und Abtastraten bis zur Grenze der Hardware (oft 400 bis 500 Hz statt 60 bis 100 Hz im Browser). Exporte landen in Downloads/Schwingungsmesser.

## Funktionen

- Erfassung: Beschleunigung (mit und ohne g), Drehrate, Lage α/β/γ, Kompass, Magnetfeld und Umgebungslicht (wenn vom Browser angeboten), Mikrofon
- Live-FFT mit Hann-, Flat-Top- oder Rechteckfenster, FFT-Länge 128 bis 8192, Mittelung (exponentiell, linear, Spitzenwert halten)
- Darstellung als Beschleunigung, Schwinggeschwindigkeit, Schwingweg oder PSD, je Achse oder als Summe
- Peak-Erkennung mit Frequenz, U/min, stärkster Achse und Ordnung f/f₁
- Zeitsignal, Spektrogramm, Referenzkurve (Ruhemessung), Messcursor
- Kennwerte: Effektiv-, Spitzen- und Spitze-Spitze-Werte von a, v und s, Scheitelfaktor, dominante Frequenzen, KB<sub>F,max</sub> (Näherung nach DIN 4150-2), Maximalwerte
- Aufnahme mit Startverzögerung und fester Dauer
- Export: Rohdaten, aufbereitete Daten (a, v, s, KB<sub>F</sub>), Welch-Spektrum, Kennwerte als CSV (deutsches oder internationales Format), komplett als JSON, Diagramme als PNG

## Hinweise

- Die Sensoren funktionieren nur über HTTPS. Auf dem iPhone fragt Safari beim Start nach der Erlaubnis für „Bewegung und Ausrichtung“.
- Browser liefern meist 60 bis 100 Werte pro Sekunde. Auswertbar ist damit der Bereich bis etwa 30 bis 50 Hz.
- Ohne Anti-Alias-Filter erscheinen Anteile oberhalb der halben Abtastrate gespiegelt bei tieferen Frequenzen.
- Die Werte ersetzen keine Messung mit einem kalibrierten Messgerät.
- Unter Einstellungen gibt es ein Demo-Signal zum Ausprobieren ohne Sensor.

## Android-App bauen

Das Projekt liegt im Ordner `android/`. Bei jeder Änderung an `index.html` oder `android/` baut GitHub Actions die APK und veröffentlicht sie als Release. Lokal: `cd android && gradle assembleDebug` (Android SDK, JDK 17, Gradle 8.7).
