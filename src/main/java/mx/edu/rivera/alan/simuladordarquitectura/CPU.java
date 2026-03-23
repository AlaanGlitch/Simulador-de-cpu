package mx.edu.rivera.alan.simuladordarquitectura;

import java.util.ArrayList;
import java.util.List;

public class CPU {

    private int AC;  
    private int DR;   
    private int TR;   
    private int PC;   
    private int IR;   
    private int INPR; 
    private int OUTR; 
    private int AR;   

    private String E = "0";
    private String I = "0";
   
    private boolean E_b;
    private boolean I_b;
    private boolean fin = false;
    
    private int SC = -1;    
    private String INST;    

    private List<Integer> memoria;

    public CPU() {
        this.memoria = new ArrayList<>();
        cargarProgramaInicial();
    }

    private void cargarProgramaInicial() {
        this.memoria.add(hexToInt("2004")); // LDA
        this.memoria.add(hexToInt("1005")); // ADD
        this.memoria.add(hexToInt("3006")); // STA
        this.memoria.add(hexToInt("7001")); // HLT
        this.memoria.add(hexToInt("0053")); // Dato A
        this.memoria.add(hexToInt("FFFF")); // Dato B
        this.memoria.add(hexToInt("ABCD")); // Dato C
    }

    public void next() {
        // ejecucion basada en el (SC)
        switch (this.SC) {
            case 0: ejecutarFaseFetchAddress(); break;
            case 1: ejecutarFaseFetchInstruction(); break;
            case 2: ejecutarFaseDecode(); break;
            case 3: ejecutarFaseControl(); break;
            case 4: ejecutarFaseExecuteMemoria(); break;
            case 5: ejecutarFaseExecuteALU(); break;
            default: break;
        }

        // Control de fin de programa o avance de ciclo
        if (this.fin) {
            System.out.println(">> El programa ha terminado.");
        } else {
            this.SC++;
        }
    }


    private void ejecutarFaseFetchAddress() { // T0
        this.AR = this.PC;
    }

    private void ejecutarFaseFetchInstruction() { // T1
        // IR <- M[AR], PC++
        this.IR = this.memoria.get(this.AR);
        this.PC++;
    }

    private void ejecutarFaseDecode() { // T2
        // Decodificación de Opcode
        String irHex = intToHex(this.IR, 4);
        this.INST = decodifica(irHex);

        // AR <- IR(0-11) (Dirección)
        String direccionHex = irHex.substring(1);
        this.AR = hexToInt(direccionHex);

        // I <- IR(15) (Bit Indirecto)
        String irBinary = intToBinary(this.IR, 16);
        boolean bitIndirecto = "1".equals(irBinary.substring(0, 1));
        
        this.I = bitIndirecto ? "1" : "0";
        this.I_b = bitIndirecto;
    }

    private void ejecutarFaseControl() { // T3
        String irHex = intToHex(this.IR, 4);
        char tipoInstruccion = irHex.charAt(0);

        if (tipoInstruccion == '7' || tipoInstruccion == 'F') {
            ejecutarInstruccionRegistroOIO();
        } else {
            if (this.I_b) { // Si es indirecto
                this.AR = this.memoria.get(this.AR); // AR <- M[AR]
            }
            
        }
    }

    private void ejecutarFaseExecuteMemoria() { // T4
        switch (this.INST) {
            case "LDA":
            case "ADD":
            case "AND":
                this.DR = this.memoria.get(this.AR);
                break;
                
            case "STA":
                this.memoria.set(this.AR, this.AC);
                this.SC = -1; // Reiniciar ciclo
                break;
                
            case "BUN":
            this.PC = this.AR;
            this.SC = -1; 
                break;
        }
    }

    private void ejecutarFaseExecuteALU() { // T5
        switch (this.INST) {
            case "LDA":
                this.AC = this.DR;
                this.SC = -1;
                break;
                
            case "ADD":
                realizarOperacionSuma();
                this.SC = -1;
                break;
                
            case "AND":
                this.AC = this.AC & this.DR;
                this.SC = -1;
                break;
        }
    }

 
    private void ejecutarInstruccionRegistroOIO() {
        switch (this.INST) {
            case "INC": this.AC++; break;
            case "HLT": this.fin = true; break;
            case "CLA": this.AC = 0; break;
            case "CLE": this.E = "0"; break;
            case "CME": this.E = "0".equals(this.E) ? "1" : "0"; break;
            
            case "CMA": 
                aplicarComplementoAC(); 
                break;
                
            case "CIR": 
                rotarDerecha(); 
                break;
                
            case "CIL": 
                rotarIzquierda(); 
                break;
                
            case "INP": 
                // Lectura de entrada
                String hexInpr = intToHex(this.INPR, 16);
                this.AC = hexToInt(hexInpr); 
                break;
                
            case "OUT": 
                String acHex = intToHex(this.AC, 4);
                this.OUTR = hexToInt(acHex.substring(2));
                break;
        }
        this.SC = -1; // Reiniciar ciclo 
    }

    private void realizarOperacionSuma() {
        this.AC += this.DR;
        
        // Verificación de acarreo (Overflow)
        String resHex = intToHex(this.AC, 5);
        this.E = resHex.substring(0, 1);
        this.AC = hexToInt(resHex.substring(1));
    }

    private void aplicarComplementoAC() {
        StringBuilder complemento = new StringBuilder();
        String binario = intToBinary(this.AC, 16);
        
        for (char bit : binario.toCharArray()) {
            complemento.append(bit == '0' ? '1' : '0');
        }
        this.AC = binaryToInt(complemento.toString());
    }

    private void rotarDerecha() { // CIR
        String acBin = intToBinary(this.AC, 16);
        String eTemp = this.E;
        
        String nuevoBin = eTemp + acBin.substring(0, 15);
        this.AC = binaryToInt(nuevoBin);
        this.E = acBin.substring(15);
    }

    private void rotarIzquierda() { // CIL
        String acBin = intToBinary(this.AC, 16);
        String eTemp = this.E;
        
        String nuevoBin = acBin.substring(1) + eTemp;
        this.AC = binaryToInt(nuevoBin);
        this.E = acBin.substring(0, 1);
    }

    private String decodifica(String hexa) {
        char op = hexa.charAt(0);
        
        switch (op) {
            case '0': case '8': return "AND";
            case '1': case '9': return "ADD";
            case '2': case 'A': return "LDA";
            case '3': case 'B': return "STA";
            case '4': case 'C': return "BUN";
        }
        if (op == '7') {
            switch (hexa) {
                case "7800": return "CLA";
                case "7400": return "CLE";
                case "7200": return "CMA";
                case "7100": return "CME";
                case "7080": return "CIR";
                case "7040": return "CIL";
                case "7020": return "INC";
                case "7001": return "HLT";
            }
        }
        
        // Instrucciones de I/O (F)
        if (op == 'F') {
            switch (hexa) {
                case "F400": return "OUT";
                case "F800": return "INP";
                case "F080": return "ION";
                case "F040": return "IOF";
            }
        }
        
        return "UNK";
    }

    public List<Integer> getMemoria() { return memoria; }
    public void setMemoria(List<Integer> memoria) { this.memoria = memoria; }

    public int getAC() { return AC; }
    public void setAC(int ac) { this.AC = ac; }

    public int getDR() { return DR; }
    public int getTR() { return TR; }
    public int getPC() { return PC; }
    public int getIR() { return IR; }
    
    public int getAR() { return AR; }
    
    public int getINPR() { return INPR; }
    public void setINPR(int n) { this.INPR = n; }

    public int getOUTR() { return OUTR; }
    
    public int getSC() { return SC; }
    public void setSC(int sc) { this.SC = sc; }

    public String getI() { return I; }
    public String getE() { return E; }
    public String getINST() { return INST; }

    public String isE() {
        return (E != null) ? "1" : "0";
    }

    public String isI() {
        return (I != null) ? "1" : "0";
    }

    public static String intToHex(int n, int chars) {
        String hex = Integer.toHexString(n).toUpperCase();
        while (hex.length() < chars) {
            hex = "0" + hex;
        }
        return hex;
    }

    public static String intToBinary(int n, int chars) {
        String bin = Integer.toBinaryString(n);
        while (bin.length() < chars) {
            bin = "0" + bin;
        }
        return bin;
    }

    public static String stringToBinary(String hex, int chars) {
        int val = Integer.parseInt(hex, 16);
        return intToBinary(val, chars);
    }

    public static int hexToInt(String hex) {
        return Integer.parseInt(hex, 16);
    }

    public static int binaryToInt(String bin) {
        return Integer.parseInt(bin, 2);
    }

    public void logRegisters() {
        System.out.println(this.toString());
    }

    @Override
    public String toString() {
        return "CPU {" +
                "AC=" + AC + ", DR=" + DR + ", TR=" + TR + 
                ", PC=" + PC + ", IR=" + IR + ", AR=" + AR + 
                ", SC=" + SC + ", INST=" + INST + '}';
    }
}