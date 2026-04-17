import java.io.*;
import java.util.*;
import com.fazecast.jSerialComm.*;

public class SerialPrinter {

    // ─── QR Code ESC/POS ─────────────────────────────────────────────
    static byte[] gerarComandoQRCode(String texto, int tamanho) throws Exception {
        byte[] data = texto.getBytes("UTF-8");
        int dataLen = data.length + 3;

        ByteArrayOutputStream ms = new ByteArrayOutputStream();

        ms.write(new byte[]{0x1D, 0x28, 0x6B, 0x04, 0x00, 0x31, 0x41, 0x32, 0x00});
        ms.write(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x43, (byte) tamanho});
        ms.write(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x45, 0x31});

        byte pL = (byte) (dataLen & 0xFF);
        byte pH = (byte) ((dataLen >> 8) & 0xFF);
        ms.write(new byte[]{0x1D, 0x28, 0x6B, pL, pH, 0x31, 0x50, 0x30});
        ms.write(data);

        ms.write(new byte[]{0x1D, 0x28, 0x6B, 0x03, 0x00, 0x31, 0x51, 0x30});

        return ms.toByteArray();
    }

    // ─── Impressao ───────────────────────────────────────────────────
    static void imprimir(SerialPort sp, String urlQrCode) throws Exception {
        byte[] inicializar  = {0x1B, 0x40};
        byte[] centralizar  = {0x1B, 0x61, 0x01};
        byte[] alinharEsq   = {0x1B, 0x61, 0x00};
        byte[] negritoOn    = {0x1B, 0x45, 0x01};
        byte[] negritoOff   = {0x1B, 0x45, 0x00};
        byte[] cortarPapel  = {0x1D, 0x56, 0x42, 0x00};
        byte[] linha        = "--------------------------------\n".getBytes("ASCII");

        sp.writeBytes(inicializar, inicializar.length);

        sp.writeBytes(centralizar, centralizar.length);
        sp.writeBytes(negritoOn, negritoOn.length);
        escreverTexto(sp, "=== MINHA EMPRESA ===\n");
        sp.writeBytes(negritoOff, negritoOff.length);
        sp.writeBytes(alinharEsq, alinharEsq.length);
        sp.writeBytes(linha, linha.length);

        escreverTexto(sp, "Produto: Caneta Azul\n");
        escreverTexto(sp, "Qtd: 2       Valor: R$ 5,00\n");
        sp.writeBytes(linha, linha.length);

        String data = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new Date());
        escreverTexto(sp, "Data: " + data + "\n");
        sp.writeBytes(linha, linha.length);

        sp.writeBytes(negritoOn, negritoOn.length);
        escreverTexto(sp, "TOTAL: R$ 10,00\n");
        sp.writeBytes(negritoOff, negritoOff.length);
        sp.writeBytes(linha, linha.length);

        if (urlQrCode != null && !urlQrCode.isEmpty()) {
            System.out.println("Enviando QR Code...");
            sp.writeBytes(centralizar, centralizar.length);
            escreverTexto(sp, "Acesse:\n");
            byte[] qrCmd = gerarComandoQRCode(urlQrCode, 5);
            sp.writeBytes(qrCmd, qrCmd.length);
            escreverTexto(sp, "\n");
        }

        escreverTexto(sp, "\n\n");
        sp.writeBytes(cortarPapel, cortarPapel.length);
    }

    static void escreverTexto(SerialPort sp, String texto) throws Exception {
        byte[] bytes = texto.getBytes("ASCII");
        sp.writeBytes(bytes, bytes.length);
    }

    // ─── Main ────────────────────────────────────────────────────────
    public static void main(String[] args) {
        String urlQrCode = "https://gertec.com.br";
        SerialPort impressora = null;
        Scanner scanner = new Scanner(System.in);

        try {
            // Lista portas disponíveis com descricao do dispositivo
            SerialPort[] portas = SerialPort.getCommPorts();
            System.out.println("Portas disponiveis:");
            for (SerialPort p : portas)
                System.out.println("  " + p.getSystemPortName() + " - " + p.getPortDescription());
            System.out.println();

            // Pede a porta manualmente
            System.out.print("Digite a porta da impressora (ex: COM37): ");
            String portaManual = scanner.nextLine().trim();

            impressora = SerialPort.getCommPort(portaManual);
            impressora.setComPortParameters(9600, 8, SerialPort.ONE_STOP_BIT, SerialPort.NO_PARITY);
            impressora.setComPortTimeouts(SerialPort.TIMEOUT_WRITE_BLOCKING, 0, 2000);

            if (!impressora.openPort()) {
                System.out.println("Nao foi possivel abrir a porta " + portaManual);
                return;
            }

            System.out.println("Conectado em: " + portaManual);

            imprimir(impressora, urlQrCode);
            System.out.println("Impressao concluida com sucesso!");

        } catch (Exception ex) {
            System.out.println("Erro: " + ex.getMessage());
        } finally {
            if (impressora != null && impressora.isOpen())
                impressora.closePort();

            System.out.println("Porta serial fechada.");
            System.out.println("\nPressione Enter para sair...");
            scanner.nextLine();
        }
    }
}