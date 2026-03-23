package mx.edu.rivera.alan.simuladordarquitectura;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Scanner;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.util.Duration;

public class PrimaryController implements Initializable {
    
    @FXML private TextField localidad;
    @FXML private TextField instruccion;
    @FXML private TableView<String[]> tabla;
    @FXML private TableColumn<String[], String> localidadCol;
    @FXML private TableColumn<String[], String> instruccionCol;

    @FXML private TextField AR;
    @FXML private TextField AC;
    @FXML private TextField IR;
    @FXML private TextField IR_1;
    @FXML private TextField IR_2;
    @FXML private TextField IR_3;
    @FXML private TextField PC;
    @FXML private TextField TR;
    @FXML private TextField DR;
    @FXML private TextField INST;
    @FXML private TextField INPR;
    @FXML private TextField OUTR;
    @FXML private TextField SC;
    @FXML private TextField E;
    @FXML private TextField I;
    @FXML private ImageView imagen;
    @FXML private ImageView imagen2;
    
    private CPU cpu;
    private List<Integer> memoria;
    private String IR_bin_1 = "0";
    private String IR_bin_2 = "000";
    private String IR_bin_3 = "000000000000";
    
    private boolean finalizado = false;
    
    @FXML
    private void switchToSecondary() throws IOException {
        App.setRoot("secondary");
    }
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        cpu = new CPU();
        memoria = cpu.getMemoria();

        localidadCol.setCellValueFactory(cellData ->
            new javafx.beans.property.SimpleStringProperty(cellData.getValue()[0])
        );
        instruccionCol.setCellValueFactory(cellData ->
            new javafx.beans.property.SimpleStringProperty(cellData.getValue()[1])
        );
        
        IR_1.setText(IR_bin_1);
        IR_2.setText(IR_bin_2);
        IR_3.setText(IR_bin_3);
        
        INPR.setText("00");
        SC.setText("00");

        actualizarTabla();
        System.out.println(cpu);
    }
    
    @FXML
    private void cargar() {
        finalizado = false;
        FileChooser fc = new FileChooser();
        File f = fc.showOpenDialog(SC.getScene().getWindow());
        
        if (f != null) {
            try {
                Scanner sc = new Scanner(f);
                List<Integer> memTemp = new ArrayList<>();
                while (sc.hasNext()) {
                    memTemp.add(CPU.hexToInt(sc.nextLine()));
                }
                System.out.println(memTemp.size() + " instrucciones cargadas");
                cpu = new CPU();
                
                cpu.setMemoria(memTemp);
                memoria = memTemp;
                actualizarTabla();
                updateRegisters(cpu);
                
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
    
    @FXML
    private void siguiente() throws InterruptedException {
        cpu.next();
        updateRegisters(cpu);
        updateIRBinario();
        cpu.logRegisters();
    }
    
    @FXML
    private void updateINPRAndProceed() {
        String inprText = INPR.getText().trim().toUpperCase();

        while (!inprText.matches("[0-9A-F]{2}")) {
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.ERROR
            );
            alert.setTitle("Invalid Input");
            alert.setHeaderText(null);
            alert.setContentText("INPR must be a 2-character hexadecimal string (00-FF).");
            alert.showAndWait();

            INPR.setText("00");
            INPR.requestFocus();
            return;
        }
        cpu.setINPR(CPU.hexToInt(inprText));
    }
    
    private void updateRegisters(CPU cpu) throws InterruptedException {
        AR.setText(CPU.intToHex(cpu.getAR(), 3));
        IR.setText(CPU.intToHex(cpu.getIR(), 4));
        PC.setText(CPU.intToHex(cpu.getPC(), 3));
        TR.setText(CPU.intToHex(cpu.getTR(), 4));
        DR.setText(CPU.intToHex(cpu.getDR(), 4));
        
        updateINPRAndProceed();
        
        INST.setText(cpu.getINST());
        OUTR.setText(CPU.intToHex(cpu.getOUTR(), 2));
        AC.setText(CPU.intToHex(cpu.getAC(), 4));
        E.setText(cpu.getE());
        I.setText(cpu.getI() + "");
        SC.setText(CPU.intToHex(cpu.getSC(), 2));
        
        if (!finalizado) {
            String scHex = CPU.intToHex(cpu.getSC(), 2);
            
            // pausa LOCAL nueva para cada actualización
            PauseTransition pauseLocal = new PauseTransition(Duration.seconds(1));

            switch (scHex) {
                case "00":
                    cargarImagenSegura("Diagrama4.png", imagen2); // imagen2 reset
                    cargarImagenSegura("T0.png", imagen);         // imagen ciclo
                    break;
                case "01":
                    cargarImagenSegura("T1.png", imagen);
                    break;
                case "02":
                    cargarImagenSegura("T2.png", imagen);
                    break;
                case "03":
                    IR_bin_2 = CPU.stringToBinary(IR.getText(), 16).substring(1, 4);
                    
                    if ("111".equals(IR_bin_2)) { // Instrucción Referencia a Registro o I/O
                        System.out.println("Indirecto / Registro / IO");
                        cargarImagenSegura("T3.2.png", imagen);
                        
                        if ("0".equals(cpu.getI())) {
                            cargarImagenSegura("T3.5.png", imagen);
                            if ("HLT".equals(cpu.getINST())) {
                                finalizado = true;
                            }
                        } else {
                            cargarImagenSegura("T3.6.png", imagen);
                        }
                    } else { // Instrucción Referencia a Memoria
                        cargarImagenSegura("T3.1.png", imagen);
                        
                        if ("0".equals(cpu.getI())) {
                            cargarImagenSegura("T3.3.png", imagen);
                        } else {
                            cargarImagenSegura("T3.4.png", imagen);
                        }

                        // Pausa
                        pauseLocal.setOnFinished(event -> {
                            cargarImagenSegura("T3.7.png", imagen);
                        });
                        pauseLocal.play();
                    }
                    break;

                case "04":
                    // Ver que instrucción llega realmente
                    String instruccionT4 = cpu.getINST().trim().toUpperCase();
                    System.out.println("DEBUG T4: Instrucción detectada -> " + instruccionT4);

                    switch (instruccionT4) {
                        case "STA":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T4_STA.png", imagen2));
                            pauseLocal.play();
                            // Actualización lógica inmediata
                            memoria.set(CPU.hexToInt(AR.getText()), CPU.hexToInt(AC.getText()));
                            actualizarTabla();
                            break;
                        case "LDA":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T4_LDA.png", imagen2));
                            pauseLocal.play();
                            break;
                        case "ADD":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T4_ADD.png", imagen2));
                            pauseLocal.play();
                            break;
                        case "AND":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T4_AND.png", imagen2));
                            pauseLocal.play();
                            break;
                        case "BUN":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T4_BUN.png", imagen2));
                            pauseLocal.play();
                            break;
                        default:
                            System.out.println("AVISO: No hay imagen configurada para T4 " + instruccionT4);
                    }
                    break;

                case "05":
                    String instruccionT5 = cpu.getINST().trim().toUpperCase();
                    System.out.println("DEBUG T5: Instrucción detectada -> " + instruccionT5);

                    switch (instruccionT5) {
                        case "LDA":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T5_LDA.png", imagen2));
                            pauseLocal.play();
                            break;
                        case "ADD":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T5_ADD.png", imagen2));
                            pauseLocal.play();
                            break;
                        case "AND":
                            pauseLocal.setOnFinished(ev -> cargarImagenSegura("T5_AND.png", imagen2));
                            pauseLocal.play();
                            break;
                         default:
                            System.out.println("AVISO: No hay imagen configurada para T5 " + instruccionT5);
                    }
                    break;
            }
        }
    }
    
    private void cargarImagenSegura(String nombreArchivo, ImageView vistaDestino) {
        try {
            if (getClass().getResourceAsStream(nombreArchivo) != null) {
                vistaDestino.setImage(new Image(getClass().getResourceAsStream(nombreArchivo)));
            } else {
                System.out.println("ERROR DE ARCHIVO: No encuentro '" + nombreArchivo + "'");
            }
        } catch (Exception e) {
            System.out.println("Error inesperado cargando imagen: " + nombreArchivo);
        }
    }

    private void updateIRBinario() {
        String IR_binario = CPU.stringToBinary(IR.getText(), 16);
        IR_bin_1 = String.valueOf(IR_binario.charAt(0));
        IR_bin_2 = IR_binario.substring(1, 4);
        IR_bin_3 = IR_binario.substring(4, 16);
        // IR_bin_4 = String.valueOf(IR_binario.charAt(1)); // No usado

        IR_1.setText(IR_bin_1);
        IR_2.setText(IR_bin_2);
        IR_3.setText(IR_bin_3);
    }
    
    @FXML
    private void guardar() {
        int localidad_entero = CPU.hexToInt(localidad.getText());
        
        if (localidad_entero >= memoria.size()) {
            for (int i = memoria.size(); i < localidad_entero; i++) {
                this.memoria.add(0);
            }
            this.memoria.add(CPU.hexToInt(instruccion.getText()));
        } else {
            this.memoria.set(localidad_entero, CPU.hexToInt(instruccion.getText()));
        }
        
        System.out.println(memoria);
        SC.setText("00");
        actualizarTabla();
    }
    
    @FXML
    private void actualizarTabla() {
        tabla.getItems().clear();
        for (int i = 0; i < memoria.size(); i++) {
            tabla.getItems().add(new String[]{
                String.format("%02X", i),
                String.format("%04X", memoria.get(i))
            });
        }
    }

    @FXML
    private void salir() {
        javafx.application.Platform.exit();
    }
}