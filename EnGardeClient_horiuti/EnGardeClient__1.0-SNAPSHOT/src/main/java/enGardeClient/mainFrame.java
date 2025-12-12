/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/GUIForms/JFrame.java to edit this template
 */


package enGardeClient;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import engarde.gui.EnGardeGUI;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

import java.util.HashSet;
import java.util.Scanner;

/**
 *
 * @author ktajima
 */
public class mainFrame extends javax.swing.JFrame implements ActionListener {

    private String serverAddress;
    private int serverPort;

    // Socket版
    private Socket connectedSocket = null;
    private BufferedReader serverReader;
    private MessageReceiver receiver;
    private PrintWriter serverWriter;

    // 表示部分のドキュメントを管理するクラス
    private DefaultStyledDocument document_server;
    private DefaultStyledDocument document_system;

    /** HashMapを送るメソッド */
    private void sendMassageWithSocket(HashMap<String, String> data) throws IOException, InterruptedException {
        StringBuilder response = new StringBuilder();
        ObjectMapper mapper = new ObjectMapper();
        // response.append("<json>");
        response.append(mapper.writeValueAsString(data));
        // response.append("</json>");
        this.serverWriter.println(response.toString());
        this.serverWriter.flush();
        // DEBUG
        this.printMessage("[Sent]" + data.toString());
        // DEBUG
    }

    /** 指定した文字列を送るメソッド */
    private void sendMassageWithSocket(String message) throws IOException, InterruptedException {
        this.serverWriter.println(message);
        this.serverWriter.flush();
        // DEBUG
        this.printMessage("[Sent]" + message);
        // DEBUG
    }

    private void connectToServer() {
        this.serverAddress = this.jTextField1.getText();
        this.serverPort = Integer.parseInt(this.jTextField2.getText());

        // Socket版
        try {
            this.connectedSocket = new Socket(this.serverAddress, this.serverPort);
            this.serverReader = new BufferedReader(new InputStreamReader(connectedSocket.getInputStream()));
            this.serverWriter = new PrintWriter(new OutputStreamWriter(connectedSocket.getOutputStream()));

            this.receiver = new MessageReceiver(this);
            this.receiver.start();
            this.printMessage("サーバに接続しました。");

        } catch (IOException ex) {
            this.printMessage("サーバに接続できませんでした。");
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    /**
     * スレッドに読み込みを行わせる用の取り出しメソッド
     * 
     * @return
     */
    public BufferedReader getServerReader() {
        return this.serverReader;
    }

    /**
     * スレッドから読みこんだメッセージを受信するメソッド
     * 
     * @param message
     */
    public void receiveMessageFromServer(String message) {
        this.showRecivedMessage(message);
        try {
            // JSON -> HashMAP
            ObjectMapper mapper = new ObjectMapper();
            HashMap<String, String> de_map = mapper.readValue(message, HashMap.class);
            //HashMap<String, String> de_map = mapper.readValue(message, new TypeReference<HashMap<String, String>>() {});

            this.receiveDataFromServer(de_map);

        } catch (JsonProcessingException ex) {
        }
    }

    /**
     * GUI上に受信したメッセージを表示するメソッド
     * 
     * @param message
     */
    public void showRecivedMessage(String message) {
        try {
            SimpleAttributeSet attribute = new SimpleAttributeSet();
            attribute.addAttribute(StyleConstants.Foreground, Color.BLACK);
            // ドキュメントにその属性情報つきの文字列を挿入
            document_server.insertString(document_server.getLength(), message + "\n", attribute);
            this.jTextArea1.setCaretPosition(document_server.getLength());

        } catch (BadLocationException ex) {
        }
    }

    /**
     * GUI上にシステムメッセージを表示するメソッド
     * 
     * @param message
     */
    public void printMessage(String message) {
        System.out.println(message);
        try {
            SimpleAttributeSet attribute = new SimpleAttributeSet();
            attribute.addAttribute(StyleConstants.Foreground, Color.BLACK);
            // ドキュメントにその属性情報つきの文字列を挿入
            document_system.insertString(document_system.getLength(), message + "\n", attribute);
            this.jTextArea3.setCaretPosition(document_system.getLength());

        } catch (BadLocationException ex) {
        }
    }

    private int myPlayerID = -1;
    private int selectedAlgorithm = 1;// 選択されるアルゴリズム
    private int FirstPosition;// 自分の初期位置
    private int distanceFromOrigin;
    private boolean isselection = true;//選択アルゴリズム用
    private int R = 0;//ラウンド数


    /**
     * データハンドリングメソッド
     * 
     * @param data
     */
    public void receiveDataFromServer(HashMap<String, String> data) {
        if (!data.containsKey("Type")) {
            return;
        }
        try {
            String type = data.get("Type");
            switch (type) {
                case "ConnectionStart":
                    // 自分の番号の確定
                    this.myPlayerID = Integer.parseInt(data.get("ClientID"));
                    if (myPlayerID == 0) {
                        FirstPosition = 1;
                    } else {
                        FirstPosition = 23;
                    }
                    // なまえの入力
                    this.sendMyName();
                    this.view = new EnGardeGUI();
                    this.view.addEventListener(this);
                    break;
                case "NameReceived":
                    break;
                case "BoardInfo":
                    this.showBoard(data);
                    break;
                case "HandInfo":
                    for (int i = 0; i < 5; i++) {
                        Mycard_KnownCards[i] = 0;
                    }
                    this.showHand(data);
                    break;
                case "Accept":
                System.out.println("Round: " + R);
                    if(isselection){
                        AlgorithmSelection();
                        //Scanner scanner = new Scanner(System.in);
                        //System.out.println("入力待ち：");
                        //String input = scanner.nextLine(); // ユーザーの入力を待つ
                    }
                    reset();
                    if (selectedAlgorithm == 0) {
                        AlgorithmA();
                    } else if (selectedAlgorithm == 1) {
                        AlgorithmB();
                    }
                    break;
                case "Played":
                    this.ShowEnemyMove(data);
                    break;
                case"RoundEnd":
                    this.Initialization();
                    this.updateResult(data);
                    break;
                default:
            }
        } catch (IOException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        } catch (InterruptedException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private EnGardeGUI view;
    private ArrayList<Integer> myCardList = new ArrayList<>();
    private ArrayList<Integer> uniquemyCardList = new ArrayList<>();// 手札のカードの種類のリスト(重複なし)
    private int[] Discard_KnownCards = new int[5];// 墓地の各カード枚数
    private int[] Mycard_KnownCards = new int[5];// 手札のカード枚数
    private int[] AllKnownCards = new int[5];// 墓地+手札の各カード枚数
    private int player0Score;// player0の勝利数
    private int player1Score;// player1の勝利数
    private int player0Position;// player0の位置
    private int player1Position;// player1の位置
    private int DeckCount;// 山札の残り枚数
    private int distance;// 自分と相手との距離(自分のマスの一つ前から相手の真下のマスまでの数)
    private int justCount = 0;// 攻撃できるカードの枚数
    private int mycard_max = 0;// 手札の出せる最大カード
    private double[] ForwardEvaluation = new double[5];// Forwardの評価値管理
    private double[] BackwardEvaluation = new double[5];// Backwardの評価値管理
    private double AttackEvaluation = 0.0;// Attackの評価値

    
    //private int [] R_result = new int [100];//100試合の勝敗結果
    private ArrayList<Integer> Result_A = new ArrayList<>();//Aの戦績
    private ArrayList<Integer> Result_B = new ArrayList<>();//Bの戦績
    private int lossStrek_A = 0;//Aの直近の連敗数
    private int lossStrek_B = 0;//Bの直近の連敗数
    private double Evaluation_Alg =0;//アルゴリズムの評価値(負の値でアルゴリズムA、正の値でアルゴリズムBを表す)
    private double compensationFactor;//初期手札補正値


    private void Initialization() {
        justCount = 0;
        mycard_max = 0;
        AttackEvaluation = 0;
        Evaluation_Alg = 0;
        compensationFactor = 0;
        isselection = true;
        R += 1;
        for (int i = 0; i < 5; i++) {
            ForwardEvaluation[i] = 0;
            BackwardEvaluation[i] = 0;
            Discard_KnownCards[i] = 0;
            Mycard_KnownCards[i] = 0;
            AllKnownCards[i] = 0;
        }
    }

    private void updateResult(HashMap<String, String> data){
        int RWinner =Integer.parseInt(data.get("RWinner"));
        if(RWinner == myPlayerID){
            if(selectedAlgorithm == 0){
                lossStrek_A = 0;
                Result_A.add(1);
                Result_B.add(0);
            }else{
                lossStrek_B = 0;
                Result_B.add(1);
                Result_A.add(0);
            }
        }else{
            if(selectedAlgorithm == 0){
                lossStrek_A += 1;
            }
            if(selectedAlgorithm == 1){
                lossStrek_B += 1;
            }
        }
    }

    private void reset(){
        justCount = 0;
        mycard_max = 0;
        AttackEvaluation = 0;
        for (int i = 0; i < 5; i++) {
            ForwardEvaluation[i] = 0;
            BackwardEvaluation[i] = 0;
        }
    }

    /** 現在のボードの描画 */
    private void showBoard(HashMap<String, String> data) {
        // {"Type":"BoardInfo","PlayerPosition_1":"23","NumofDeck":"15","CurrentPlayer":"0","PlayerPosition_0":"1","From":"Server","To":"Client","PlayerScore_0":"0","PlayerScore_1":"0"}
        int currentPlayer = Integer.parseInt(data.get("CurrentPlayer"));
        player0Score = Integer.parseInt(data.get("PlayerScore_0"));
        player1Score = Integer.parseInt(data.get("PlayerScore_1"));
        player0Position = Integer.parseInt(data.get("PlayerPosition_0"));
        player1Position = Integer.parseInt(data.get("PlayerPosition_1"));
        DeckCount = Integer.parseInt(data.get("NumofDeck"));
        distance = Math.abs(player0Position - player1Position);
        if (myPlayerID == 0) {// 端からの距離計算
            distanceFromOrigin = Math.abs(FirstPosition - player0Position);
        } else {
            distanceFromOrigin = Math.abs(FirstPosition - player1Position);
        }
        this.view.setDrawData(currentPlayer, player0Score, player1Score, player0Position, player1Position, DeckCount,
                new ArrayList<Integer>(), new ArrayList<Integer>());
        this.view.setPlayerHand(myPlayerID, myCardList);
        this.view.setVisible(true);
    }

    /** 手札の状況 */
    private void showHand(HashMap<String, String> data) {
        // {Hand3=1, Hand4=3, Type=HandInfo, Hand5=1, Hand1=5, Hand2=4, From=Server,
        // To=Client}
        this.myCardList.clear();
        String[] keys = { "Hand1", "Hand2", "Hand3", "Hand4", "Hand5" };
        for (String key : keys) {
            if (data.containsKey(key)) {
                this.myCardList.add(Integer.parseInt(data.get(key)));
                Mycard_KnownCards[Integer.parseInt(data.get(key))-1] += 1;
            }
        }
        // myCardList の重複を排除して uniquemyCardList を作成する
        uniquemyCardList = new ArrayList<>(new HashSet<>(myCardList));
        this.view.setPlayerHand(myPlayerID, myCardList);
        try {
            this.sendEvaluateMessage();
        } catch (IOException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        } catch (InterruptedException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        this.view.setVisible(true);
    }

    private void sendMyName() throws IOException, InterruptedException {
        String inputValue = JOptionPane.showInputDialog("Please your player name");
        // JSON構成
        // likes
        // <json>{"Type":"PlayerName","From":"Client","To":"Server","Name":"Simple"}</json>
        HashMap<String, String> response = new HashMap<>();
        response.put("From", "Client");
        response.put("To", "Server");
        response.put("Type", "PlayerName");
        response.put("Name", inputValue);
        StringBuilder sbuf = new StringBuilder();
        try {
            ObjectMapper mapper = new ObjectMapper();
            // sbuf.append("<json>");
            sbuf.append(mapper.writeValueAsString(response));
            // sbuf.append("</json>");
        } catch (JsonProcessingException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (sbuf.length() > 0) {
            this.sendMassageWithSocket(sbuf.toString());
        }

    }

    private void sendForwardMessage(int cardNumber) throws IOException, InterruptedException {
        if (!this.myCardList.contains(cardNumber)) {
            return;
        }
        // JSON構成
        // likes
        // <json>{"Type":"PlayerName","From":"Client","To":"Server","Name":"Simple"}</json>
        HashMap<String, String> response = new HashMap<>();
        response.put("From", "Client");
        response.put("To", "Server");
        response.put("Type", "Play");
        response.put("Direction", "F");
        response.put("MessageID", "101");
        response.put("PlayCard", Integer.toString(cardNumber));

        Discard_KnownCards[cardNumber - 1] += 1;

        StringBuilder sbuf = new StringBuilder();
        try {
            ObjectMapper mapper = new ObjectMapper();
            // sbuf.append("<json>");
            sbuf.append(mapper.writeValueAsString(response));
            // sbuf.append("</json>");
        } catch (JsonProcessingException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (sbuf.length() > 0) {
            this.sendMassageWithSocket(sbuf.toString());
        }
    }

    private void sendBackwardMessage(int cardNumber) throws IOException, InterruptedException {
        if (!this.myCardList.contains(cardNumber)) {
            return;
        }
        // JSON構成
        // likes
        // <json>{"Type":"PlayerName","From":"Client","To":"Server","Name":"Simple"}</json>
        HashMap<String, String> response = new HashMap<>();
        response.put("From", "Client");
        response.put("To", "Server");
        response.put("Type", "Play");
        response.put("Direction", "B");
        response.put("MessageID", "101");
        response.put("PlayCard", Integer.toString(cardNumber));

        Discard_KnownCards[cardNumber - 1] += 1;

        StringBuilder sbuf = new StringBuilder();
        try {
            ObjectMapper mapper = new ObjectMapper();
            // sbuf.append("<json>");
            sbuf.append(mapper.writeValueAsString(response));
            // sbuf.append("</json>");
        } catch (JsonProcessingException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (sbuf.length() > 0) {
            this.sendMassageWithSocket(sbuf.toString());
        }
    }

    private void sendAttackMessage(int cardNumber, int cardCount) throws IOException, InterruptedException {
        if (!this.myCardList.contains(cardNumber)) {
            return;
        }
        // JSON構成
        // <json>{"Type":"Play","PlayCard":"4","From":"Client","To":"Server","NumOfCard":"2","MessageID":"102"}</json>
        HashMap<String, String> response = new HashMap<>();
        response.put("From", "Client");
        response.put("To", "Server");
        response.put("Type", "Play");
        response.put("NumOfCard", "B");
        response.put("MessageID", "102");
        response.put("NumOfCard", Integer.toString(cardCount));
        response.put("PlayCard", Integer.toString(cardNumber));

        Discard_KnownCards[cardNumber - 1] += cardCount * 2;

        StringBuilder sbuf = new StringBuilder();
        try {
            ObjectMapper mapper = new ObjectMapper();
            // sbuf.append("<json>");
            sbuf.append(mapper.writeValueAsString(response));
            // sbuf.append("</json>");
        } catch (JsonProcessingException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (sbuf.length() > 0) {
            this.sendMassageWithSocket(sbuf.toString());
        }
    }

    /** このメソッドは単に固定値を送るだけ */
    private void sendEvaluateMessage() throws IOException, InterruptedException {
        // JSON構成
        // <json>{"Type":"Evaluation","PlayCard":"4","From":"Client","To":"Server","NumOfCard":"2","MessageID":"102"}</json>
        
        //評価値を0~1の間に正規化
        double[] F = normalization(ForwardEvaluation);
        double[] B = normalization(BackwardEvaluation);

        HashMap<String, String> response = new HashMap<>();
        response.put("From", "Client");
        response.put("To", "Server");
        response.put("Type", "Evaluation");
        response.put("1F", String.valueOf(F[0]));
        response.put("2F", String.valueOf(F[1]));
        response.put("3F", String.valueOf(F[2]));
        response.put("4F", String.valueOf(F[3]));
        response.put("5F", String.valueOf(F[4]));
        response.put("1B", String.valueOf(B[0]));
        response.put("2B", String.valueOf(B[1]));
        response.put("3B", String.valueOf(B[2]));
        response.put("4B", String.valueOf(B[3]));
        response.put("5B", String.valueOf(B[4]));

        StringBuilder sbuf = new StringBuilder();
        try {
            ObjectMapper mapper = new ObjectMapper();
            // sbuf.append("<json>");
            sbuf.append(mapper.writeValueAsString(response));
            // sbuf.append("</json>");
        } catch (JsonProcessingException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        if (sbuf.length() > 0) {
            this.sendMassageWithSocket(sbuf.toString());
        }
    }

    private double[] normalization(double[] Evaluation_Arr){
        // 最小値と最大値を取得
        double min = Arrays.stream(Evaluation_Arr).min().orElse(Double.MAX_VALUE);
        double max = Arrays.stream(Evaluation_Arr).max().orElse(Double.MIN_VALUE);
    
        // 正規化した値を格納する新しい配列
        double[] normalizedNumbers = new double[Evaluation_Arr.length];
    
        // 各要素を正規化し、新しい配列に格納
        for (int i = 0; i < Evaluation_Arr.length; i++) {
            double normalizedValue = (Evaluation_Arr[i] - min) / (max - min);
            normalizedNumbers[i] = normalizedValue;
        }
    
        return normalizedNumbers;
    }

    public void AlgorithmSelection() {
        RenewMycardInfo();    
        if(R<14){//14回以下の調査期間の処理(初期値0だからR<15じゃない)
            if(R%2==0){
                selectedAlgorithm = 1;//偶数の時はB
                System.out.println("\nAの調査ラウンド\n");
            }else{
                selectedAlgorithm = 0;//奇数の時はA
                System.out.println("\nBの調査ラウンド\n");
            }
        }else{//14以降の評価値の処理
            //連敗処理
            if(lossStrek_A >= 3){
                lossStrek_A = 1;
                selectedAlgorithm = 1;
                System.out.println("\nAが三連敗したので、Bに移行\n");
                isselection = false;
                return;
            }else if(lossStrek_B >= 3){
                lossStrek_B = 1;
                selectedAlgorithm = 0;
                System.out.println("\nBが三連敗したので、Aに移行\n");
                isselection = false;
                return;
            }

            //勝敗評価値
            double Win_A=0;
            double Win_B=0;
            for(int element : Result_A){
                if(element == 1){
                    Win_A += 1;
                }
            }
            for(int element : Result_B){
                if(element == 1){
                    Win_B += 1;
                }
            }
            
            Evaluation_Alg = (Win_B/R)*50 - (Win_A/R)*50;//勝敗を評価値へ反映

            //初期手札補正値の処理
            for(int i=0;i<5;i++){
                if(i<=3 &&  Mycard_KnownCards[i] >=3){
                    compensationFactor += 8;
                }

                if(i==3 && Mycard_KnownCards[i] >=4){
                    compensationFactor -= 15;
                }

                if(i>=4 && Mycard_KnownCards[i] >=3){
                    compensationFactor -=10;
                }

                //手札の種類や持ちカードの数字に着目した評価値
                if(i>=3){
                    compensationFactor -= Mycard_KnownCards[i]*2;
                }
                compensationFactor += uniquemyCardList.size()*2;
            }

            Evaluation_Alg += compensationFactor;//初期手札補正値を評価値へ反映

            //評価値に応じてアルゴリズム選択
            if(Evaluation_Alg >0){
                selectedAlgorithm = 1;
                System.out.println("アルゴリズムBを選択");
            }else{
                selectedAlgorithm = 0;
                System.out.println("アルゴリズムAを選択");
            }
            System.out.println("Evaluation_Alg : " + Evaluation_Alg);
        }
        //選択アルゴリズム関数専用のフラグをfalseにする
        isselection = false;
    }

    private void AlgorithmA() {
        RenewMycardInfo();
        if(justCount != 0){
            try {
                this.sendAttackMessage(distance, justCount);
                return;
            } catch (IOException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            } catch (InterruptedException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    
        if(distance >= 11){//離れていたら、手札の最大カード
            try {
                this.sendForwardMessage(mycard_max);
                System.out.println("距離が" + distance + "なので、最大カード" + mycard_max + "を出します。");
                return;
            } catch (IOException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            } catch (InterruptedException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
    
        CalculateEvaluation_A();
        String[] result = findMaxValueAndIndex(ForwardEvaluation, BackwardEvaluation, AttackEvaluation);// 各評価値から最大の値を保持する配列or変数+インデックスを見つける
        String selectedName = result[0];
        int selectedIndex = Integer.parseInt(result[1]);
        switch (selectedName) {
            case "Forward":
                try {
                    this.sendForwardMessage(selectedIndex + 1);
                    //Discard_KnownCards[selectedIndex] += 1;
                    System.out.println(selectedIndex + 1 + "前進します");
                    return;
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
            case "Backward":
                try {
                    this.sendBackwardMessage(selectedIndex + 1);
                    //Discard_KnownCards[selectedIndex] += 1;
                    System.out.println(selectedIndex + 1 + "後退します");
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
        }
    }

    private void CalculateEvaluation_A() {
        for (int card : uniquemyCardList) {
            int[] result = CalculateNewDistance(card);
            int ForwardPosition = result[0];
            int BackwardPosition = result[1];
            int ForwardDistance = result[2];
            int BackwardDistance = result[3];
            // ここに各カードに対する処理を記述
            //if(ForwardDistance == uniquemyCardList){
            if(ForwardDistance > 0){
                // if(myCardList != uniquemyCardList){
                    
                //     ForwardDistance += 1;
                // }
                if(ForwardDistance <= 5){
                    if (uniquemyCardList.contains(ForwardDistance)) { //移動後の距離のカードを含むんでいるか
                        ForwardEvaluation[card -1] += 10;    
                    } else {
                        ForwardEvaluation[card -1] += Math.pow(2, AllKnownCards[ForwardDistance -1]) / 4.5; //枚数とは、墓地と手札の合計
                        System.out.println(card + "を処理します。");
                    }
                } else {
                    ForwardEvaluation[card -1] += Math.pow(2, 5) / 4.5; //距離6以上は5枚ある状態と同義2^5
                }
            }
            if(BackwardPosition >= 1 && BackwardPosition <= 23){
                if(BackwardDistance <= 5){
                    if (uniquemyCardList.contains(BackwardDistance)) { //移動後の距離のカードを含むんでいるか
                        BackwardEvaluation[card -1] += 10;    
                    } else {
                        BackwardEvaluation[card -1] += Math.pow(2, AllKnownCards[BackwardDistance -1]) / 4.5; //枚数とは、墓地と手札の合計
                        System.out.println(card + "を処理します。");
                    }
                } else {
                    BackwardEvaluation[card -1] += Math.pow(2, 5) / 4.5; //距離6以上は5枚ある状態と同義2^5
                }
            }
        }
        //Scanner scanner = new Scanner(System.in);
        //System.out.println("入力待ち：");
        //String input = scanner.nextLine(); // ユーザーの入力を待つ
    }

    private void AlgorithmB() {
        RenewMycardInfo();
        if (distance >= 11) {// 離れていたら、手札の最大カード
            try {
                this.sendForwardMessage(mycard_max);
                System.out.println(System.lineSeparator() + "///距離が" + distance + "なので、最大カード" + mycard_max + "を出します。" + System.lineSeparator());
                return;
            } catch (IOException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            } catch (InterruptedException ex) {
                Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        CalculateEvaluation_B();// 評価値計算
        String[] result = findMaxValueAndIndex(ForwardEvaluation, BackwardEvaluation, AttackEvaluation);// 各評価値から最大の値を保持する配列or変数+インデックスを見つける
        String selectedName = result[0];
        int selectedIndex = Integer.parseInt(result[1]);
        switch (selectedName) {
            case "Attack":
                try {
                    this.sendAttackMessage(distance, justCount);
                    //この処理はsendAttackMessageで実装されてね？Discard_KnownCards[distance-1] += justCount*2;
                    System.out.println(distance + "を" + justCount + "枚使用して攻撃します。");
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
            case "Forward":
                try {
                    this.sendForwardMessage(selectedIndex + 1);
                    //この処理はsendForwardMessageで実装されてね？Discard_KnownCards[selectedIndex] += 1;
                    System.out.println(selectedIndex + 1 + "前進します");
                    return;
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
            case "Backward":
                try {
                    this.sendBackwardMessage(selectedIndex + 1);
                    //この処理はsendBackwardMessageで実装されてね？Discard_KnownCards[selectedIndex] += 1;
                    System.out.println(selectedIndex + 1 + "後退します");
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }
                break;
        }
    }

    private void CalculateEvaluation_B() {
        System.out.println(System.lineSeparator() + "B : 評価値計算開始");
        // 確殺or反撃なしの攻撃判定
        if (justCount != 0 && Discard_KnownCards[distance - 1] != 5
                && Discard_KnownCards[distance - 1] + Mycard_KnownCards[distance - 1] >= 3
                && Discard_KnownCards[distance - 1] / Mycard_KnownCards[distance - 1] != 2) {
            //System.out.println("問答無用で攻撃じゃあああああ");
            AttackEvaluation += 100;
            return;
        }

        //攻撃の評価
        if(justCount != 0){
            AttackEvaluation += justCount*3;
        }
        // 移動の評価値
        for (int currentElement : uniquemyCardList) {
            int[] result = CalculateNewDistance(currentElement);
            int ForwardPosition = result[0];
            int BackwardPosition = result[1];
            int ForwardDistance = result[2];
            int BackwardDistance = result[3];
            //System.out.println("currentElement : " + currentElement);
            //System.out.println("ForwardPosition : " + ForwardPosition);
            //System.out.println("BackwardPosition : " + BackwardPosition);
            //System.out.println("ForwardDistance : " + ForwardDistance);
            //System.out.println("BackwardDistance : " + BackwardDistance);
            if (ForwardDistance > 0) {// 敵をForwardで越えていない場合&重ならない場合
                if (ForwardDistance <= 5) {// 移動後の距離が5以内の場合
                    // Forward後のdistanceのカードが墓地に5マイ全てある状態
                    if (AllKnownCards[ForwardDistance - 1] == 5) {
                        ForwardEvaluation[currentElement - 1] += 10;
                    }

                    // 確定回避の評価
                    else if (Discard_KnownCards[ForwardDistance - 1] + Mycard_KnownCards[ForwardDistance - 1] >= 3
                            && Mycard_KnownCards[ForwardDistance - 1] != 0
                            && Discard_KnownCards[ForwardDistance - 1] / Mycard_KnownCards[ForwardDistance - 1] != 2) {
                        ForwardEvaluation[currentElement - 1] += 10;
                    }
                    else{
                        // 移動後の確率評価
                        ForwardEvaluation[currentElement - 1] += Math.pow(2.1, AllKnownCards[ForwardDistance - 1]) / 4.5;
                    }

                    
                } else {
                    ForwardEvaluation[currentElement - 1] += Math.pow(2.1, 5) / 4.5;
                }

                ForwardEvaluation[currentElement - 1] += 1/(ForwardDistance*100);//評価値が同じ場合に差異を付ける(移動後の距離が小さい方が優先)
            }

            if (BackwardPosition >= 1 && BackwardPosition <= 23) {// Backwardでエリア外に行っていない場合
                if (BackwardDistance <= 5) {// 移動後の距離が5以内の場合
                    // Backward後のdistanceのカードが墓地に5マイ全てある状態
                    if (Discard_KnownCards[BackwardDistance - 1] == 5) {
                        BackwardEvaluation[currentElement - 1] += 10;
                    }

                    // 確定回避の評価
                    else if (Discard_KnownCards[BackwardDistance - 1] + Mycard_KnownCards[BackwardDistance - 1] >= 3
                            && Mycard_KnownCards[BackwardDistance - 1] != 0 
                            && Discard_KnownCards[BackwardDistance - 1]/ Mycard_KnownCards[BackwardDistance - 1] != 2) {
                        BackwardEvaluation[currentElement - 1] += 10;
                    }
                    else{
                        // 移動後の確率評価
                        BackwardEvaluation[currentElement - 1] += Math.pow(2.1, AllKnownCards[BackwardDistance - 1]) / 4.5;
                    }


                } else {// 移動後が6以上の場合
                    BackwardEvaluation[currentElement - 1] += (Math.pow(2.1, 5) / 4.5);
                }

                // 端に近いほど評価を下げる(Backwardのみ適用)
                BackwardEvaluation[currentElement - 1] -= 12 - (12 / (1 + Math.pow(Math.E, -(distanceFromOrigin-currentElement - 4))));

                // 相手との距離が遠い程評価を下げる(今のところBackwardのみ適用)
                if (BackwardDistance >= 6) {
                    BackwardEvaluation[currentElement - 1] -= (distanceFromOrigin-currentElement - 6) / 4;
                }

                BackwardEvaluation[currentElement-1] += 1/(BackwardDistance*100);//評価値が同じ場合に差異を付ける(移動後の距離が小さい方が優先)
            }
        }


        System.out.println("AttackEvaluation : " + AttackEvaluation);
        System.out.println("ForwardEvaluation");
        for (int i = 0; i < ForwardEvaluation.length; i++) {
            System.out.println(ForwardEvaluation[i]);
        }
        System.out.println("BackwardEvaluation : ");
        for (int i = 0; i < BackwardEvaluation.length; i++) {
            System.out.println(BackwardEvaluation[i]);
        }
        System.out.println("Mycard_KnownCards : ");
        for (int i = 0; i < Mycard_KnownCards.length; i++) {
            System.out.println(Mycard_KnownCards[i]);
        }
        System.out.println("Discard_KnownCards : ");
        for (int i = 0; i < Discard_KnownCards.length; i++) {
            System.out.println(Discard_KnownCards[i]);
        }
        System.out.println("AllKnownCards : ");
        for (int i = 0; i < AllKnownCards.length; i++) {
            System.out.println(AllKnownCards[i]);
        }
        System.out.println("B : 評価値計算終了");

        //Scanner scanner = new Scanner(System.in);
        //System.out.println("入力待ち：");
        //String input = scanner.nextLine(); // ユーザーの入力を待つ

    }

    private int[] CalculateNewDistance(int addNum) {
        int ForwardPosition;// 前進後の自分がいるマス
        int BackwardPosition;// 後退後の自分がいるマス
        int ForwardDistance = distance - addNum;// 前進後のdistance
        int BackwardDistance = distance + addNum;// 後退後のdistance
        if (myPlayerID == 0) {
            ForwardPosition = player0Position + addNum;
            BackwardPosition = player0Position - addNum;
        } else {
            ForwardPosition = player1Position - addNum;
            BackwardPosition = player1Position + addNum;
        }
        return new int[] { ForwardPosition, BackwardPosition, ForwardDistance, BackwardDistance };
    }

    private void RenewMycardInfo() {
        // 手札の出すことができる最大and最小カードを見つける(多分Forward用)
        for (int card : myCardList) {
            if (card == distance) {
                justCount += 1;
            } else if (card < distance && mycard_max < card) {
                mycard_max = card;
            }
        }

        // Discard_KnownCardsとMycard_KnownCardsの各要素を足し合わせてAllKnownCardsに格納
        for (int i = 0; i < 5; i++) {
            AllKnownCards[i] = Discard_KnownCards[i] + Mycard_KnownCards[i];
        }
    }

    // 配列から最大値を見つける関数
    public static double findMaxInArray(double[] arr) {
        double maxValue = -100; // 最小の初期値
        for (double value : arr) {
            if (value > maxValue && value != 0.0) {
                maxValue = value;
            }
        }
        return maxValue;
    }

    private String[] findMaxValueAndIndex(double[] forwardEvaluation, double[] backwardEvaluation,
            double attackEvaluation) {
                //System.out.println("findMaxValueAndIndex関数実行開始");
        double maxValue = Math.max(findMaxInArray(forwardEvaluation), findMaxInArray(backwardEvaluation));
        if(attackEvaluation != 0){
            maxValue = Math.max(maxValue, attackEvaluation);
        }
        System.out.println("最大評価値 : " + maxValue);

        if (maxValue == findMaxInArray(forwardEvaluation)) {
            int maxIndex = 0;
            for (int i = 0; i < 5; i++) {
                if (forwardEvaluation[i] == maxValue) {
                    maxIndex = i;
                    break;
                }
            }
            return new String[] { "Forward", String.valueOf(maxIndex) };
        } else if (maxValue == findMaxInArray(backwardEvaluation)) {
            int maxIndex = 0;
            for (int i = 0; i < 5; i++) {
                if (backwardEvaluation[i] == maxValue) {
                    maxIndex = i;
                    break;
                }
            }
            return new String[] { "Backward", String.valueOf(maxIndex) };
        } else {
            return new String[] { "Attack", String.valueOf(100) };
        }
    }

    /**
     * Creates new form mainFrame
     */
    public mainFrame() {
        initComponents();
        this.document_server = new DefaultStyledDocument();
        this.document_system = new DefaultStyledDocument();

        this.jTextArea1.setDocument(this.document_server);
        this.jTextArea3.setDocument(this.document_system);

    }

    private void ShowEnemyMove(HashMap<String, String> data) {
        int PlayedCard = Integer.parseInt(data.get("PlayCard"));
        String MoveType = data.get("MessageID");
        if (MoveType == "102") {// 相手が攻撃した場合
            int PlayedNum = Integer.parseInt(data.get("NumOfCard"));
            PlayedNum *= 2;
            Discard_KnownCards[PlayedCard - 1] += PlayedNum;
        } else {// 相手が前後に移動した場合
            Discard_KnownCards[PlayedCard - 1] += 1;
        }

    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated
    // Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jLabel1 = new javax.swing.JLabel();
        jTextField1 = new javax.swing.JTextField();
        jLabel2 = new javax.swing.JLabel();
        jLabel3 = new javax.swing.JLabel();
        jTextField2 = new javax.swing.JTextField();
        jScrollPane1 = new javax.swing.JScrollPane();
        jTextArea1 = new javax.swing.JTextArea();
        jButton1 = new javax.swing.JButton();
        jLabel4 = new javax.swing.JLabel();
        jLabel5 = new javax.swing.JLabel();
        jScrollPane2 = new javax.swing.JScrollPane();
        jTextArea2 = new javax.swing.JTextArea();
        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jLabel6 = new javax.swing.JLabel();
        jScrollPane3 = new javax.swing.JScrollPane();
        jTextArea3 = new javax.swing.JTextArea();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);

        jLabel1.setText("2024 情報工学実験 En Garde GUI Sever 1.0");

        jTextField1.setText("localhost");

        jLabel2.setText("ServerIP");

        jLabel3.setText("Port");

        jTextField2.setText("12052");

        jTextArea1.setColumns(20);
        jTextArea1.setRows(5);
        jScrollPane1.setViewportView(jTextArea1);

        jButton1.setText("Connect");
        jButton1.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton1ActionPerformed(evt);
            }
        });

        jLabel4.setText("Recived");

        jLabel5.setText("Send JSON Data");

        jTextArea2.setColumns(20);
        jTextArea2.setRows(5);
        jScrollPane2.setViewportView(jTextArea2);

        jButton2.setText("Send");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });

        jButton3.setText("Make");
        jButton3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton3ActionPerformed(evt);
            }
        });

        jLabel6.setText("SystemMessage");

        jTextArea3.setColumns(20);
        jTextArea3.setRows(5);
        jScrollPane3.setViewportView(jTextArea3);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addContainerGap()
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addGroup(layout
                                                .createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                                .addGroup(javax.swing.GroupLayout.Alignment.LEADING,
                                                        layout.createSequentialGroup()
                                                                .addComponent(jLabel4)
                                                                .addGap(0, 327, Short.MAX_VALUE))
                                                .addGroup(layout.createSequentialGroup()
                                                        .addGroup(layout
                                                                .createParallelGroup(
                                                                        javax.swing.GroupLayout.Alignment.TRAILING,
                                                                        false)
                                                                .addComponent(jLabel3,
                                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE)
                                                                .addComponent(jLabel2,
                                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                                                        Short.MAX_VALUE))
                                                        .addPreferredGap(
                                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                                        .addGroup(layout
                                                                .createParallelGroup(
                                                                        javax.swing.GroupLayout.Alignment.LEADING,
                                                                        false)
                                                                .addComponent(jTextField1)
                                                                .addComponent(jTextField2,
                                                                        javax.swing.GroupLayout.DEFAULT_SIZE, 318,
                                                                        Short.MAX_VALUE))))
                                        .addComponent(jLabel5)
                                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING)
                                                .addComponent(jButton1)
                                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 366,
                                                        javax.swing.GroupLayout.PREFERRED_SIZE))
                                        .addComponent(jLabel6)
                                        .addGroup(layout
                                                .createParallelGroup(javax.swing.GroupLayout.Alignment.TRAILING, false)
                                                .addComponent(jScrollPane3, javax.swing.GroupLayout.Alignment.LEADING)
                                                .addGroup(layout.createSequentialGroup()
                                                        .addComponent(jButton3)
                                                        .addPreferredGap(
                                                                javax.swing.LayoutStyle.ComponentPlacement.RELATED,
                                                                javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                                        .addComponent(jButton2))
                                                .addComponent(jScrollPane2, javax.swing.GroupLayout.Alignment.LEADING,
                                                        javax.swing.GroupLayout.DEFAULT_SIZE, 366, Short.MAX_VALUE))
                                        .addComponent(jLabel1, javax.swing.GroupLayout.PREFERRED_SIZE, 266,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addContainerGap(14, Short.MAX_VALUE)));
        layout.setVerticalGroup(
                layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(jLabel1)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jTextField1, javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(jLabel2))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(jLabel3)
                                        .addComponent(jTextField2, javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(9, 9, 9)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jLabel4)
                                        .addComponent(jButton1))
                                .addGap(4, 4, 4)
                                .addComponent(jScrollPane1, javax.swing.GroupLayout.PREFERRED_SIZE, 122,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jLabel5)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jScrollPane2, javax.swing.GroupLayout.PREFERRED_SIZE, 58,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(jButton2)
                                        .addComponent(jButton3))
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(jLabel6)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(jScrollPane3, javax.swing.GroupLayout.PREFERRED_SIZE, 50,
                                        javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addContainerGap(15, Short.MAX_VALUE)));

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_jButton3ActionPerformed
        JsonMaker dialog = new JsonMaker(this, false);
        dialog.setVisible(true);
        dialog.setMainFrame(this);
    }// GEN-LAST:event_jButton3ActionPerformed

    private void jButton1ActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_jButton1ActionPerformed
        this.connectToServer();
    }// GEN-LAST:event_jButton1ActionPerformed

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {// GEN-FIRST:event_jButton2ActionPerformed
        try {
            this.sendMassageWithSocket(this.jTextArea2.getText());
        } catch (IOException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        } catch (InterruptedException ex) {
            Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
        }
        this.jTextArea2.setText("");
    }// GEN-LAST:event_jButton2ActionPerformed

    /** サブウインドウからの変更要求 */
    public void setSendText(String message) {
        this.jTextArea2.setText(message);
    }

    private int getCardID(String command) {
        int cardID = -1;
        if (command.equals("Player0_Card1")) {
            cardID = 0;
        } else if (command.equals("Player0_Card2")) {
            cardID = 1;
        } else if (command.equals("Player0_Card3")) {
            cardID = 2;
        } else if (command.equals("Player0_Card4")) {
            cardID = 3;
        } else if (command.equals("Player0_Card5")) {
            cardID = 4;
        }
        if (command.equals("Player1_Card1")) {
            cardID = 0;
        } else if (command.equals("Player1_Card2")) {
            cardID = 1;
        } else if (command.equals("Player1_Card3")) {
            cardID = 2;
        } else if (command.equals("Player1_Card4")) {
            cardID = 3;
        } else if (command.equals("Player1_Card5")) {
            cardID = 4;
        }
        return cardID;
    }

    /** GUIからのrequest処理 */
    @Override
    public void actionPerformed(ActionEvent e) {
        int type_id = e.getID();
        String command = e.getActionCommand();
        int cardID = -1;
        switch (type_id) {
            case 0:
                // 前進ボタン
                cardID = getCardID(command);
                if (cardID != -1) {
                    try {
                        int cardNum = this.myCardList.get(cardID);
                        this.sendForwardMessage(cardNum);
                    } catch (IOException ex) {
                        Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                    } catch (InterruptedException ex) {
                        Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
                break;
            case 1:
                // 後退ボタン
                cardID = getCardID(command);
                if (cardID != -1) {
                    try {
                        int cardNum = this.myCardList.get(cardID);
                        this.sendBackwardMessage(cardNum);
                    } catch (IOException ex) {
                        Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                    } catch (InterruptedException ex) {
                        Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                    }
                }
                break;
            case 2:
                // 攻撃ボタン
                ArrayList<String> selectedList = (ArrayList<String>) e.getSource();
                int cardNum = -1;
                int cardCount = 0;
                for (String cmd : selectedList) {
                    cardID = getCardID(cmd);
                    int num = this.myCardList.get(cardID);
                    if (cardNum == -1) {
                        cardNum = num;
                        cardCount = 1;
                    } else if (cardNum == num) {
                        cardCount++;
                    }
                }
                try {
                    this.sendAttackMessage(cardNum, cardCount);
                } catch (IOException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                } catch (InterruptedException ex) {
                    Logger.getLogger(mainFrame.class.getName()).log(Level.SEVERE, null, ex);
                }

                break;
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JLabel jLabel3;
    private javax.swing.JLabel jLabel4;
    private javax.swing.JLabel jLabel5;
    private javax.swing.JLabel jLabel6;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JScrollPane jScrollPane2;
    private javax.swing.JScrollPane jScrollPane3;
    private javax.swing.JTextArea jTextArea1;
    private javax.swing.JTextArea jTextArea2;
    private javax.swing.JTextArea jTextArea3;
    private javax.swing.JTextField jTextField1;
    private javax.swing.JTextField jTextField2;
    // End of variables declaration//GEN-END:variables

}

class MessageReceiver extends Thread {
    private mainFrame parent;
    private BufferedReader serverReader;
    private StringBuilder sbuf;

    // public static Pattern jsonStartEnd =
    // Pattern.compile(".*?<json>(.*)</json>.*?");
    // public static Pattern jsonEnd = Pattern.compile("(.*)</json>.*?");
    // public static Pattern jsonStart = Pattern.compile(".*?<json>(.*)");
    public static Pattern jsonStartEnd = Pattern.compile(".*?\\{(.*)\\}.*?");
    public static Pattern jsonEnd = Pattern.compile("(.*)\\}.*?");
    public static Pattern jsonStart = Pattern.compile(".*?\\{(.*)");

    public MessageReceiver(mainFrame p) {
        this.parent = p;
        this.serverReader = this.parent.getServerReader();
        this.sbuf = new StringBuilder();
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = this.serverReader.readLine()) != null) {
                Matcher startend = jsonStartEnd.matcher(line);
                Matcher end = jsonEnd.matcher(line);
                Matcher start = jsonStart.matcher(line);
                if (startend.matches()) {
                    sbuf = new StringBuilder();
                    sbuf.append("{");
                    sbuf.append(startend.group(1));
                    sbuf.append("}{");
                    this.parent.receiveMessageFromServer(sbuf.toString());
                } else if (end.matches()) {
                    sbuf.append(end.group(1));
                    sbuf.append("}{");
                    this.parent.receiveMessageFromServer(sbuf.toString());
                } else if (start.matches()) {
                    sbuf = new StringBuilder();
                    sbuf.append("{");
                    sbuf.append(start.group(1));
                } else {
                    sbuf.append(line);
                }
            }
        } catch (IOException ex) {
        }
    }

}
