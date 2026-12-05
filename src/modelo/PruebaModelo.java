package modelo;

import java.util.ArrayList;
import java.util.List;

//Esta clase comprueba que la baraja reparta bien y que el evaluador reconoce todas las jugadas
//y sabe desempatar. Esta clase es únicamente para probar
public class PruebaModelo {
	//método que convierte un texto en una lista de cartas
	//c=corazones, t=tréboles, d=diamantes, p=picas
	static List<Carta> mano(String texto){
		List<Carta> l = new ArrayList<>();
		for(String t : texto.split(" ")) {                  //para separar las cartas por espacios
			String v = t.substring(0, t.length() - 1);
			char p = t.charAt(t.length() - 1);
			
			int valor;
			if(v.equals("A")) {
				valor = 14;
			}else if(v.equals("K")) {
				valor = 13;
			}else if(v.equals("Q")) {
				valor = 12;
			}else if(v.equals("J")) {
				valor = 11;
			}else {
				valor = Integer.parseInt(v);
			}
			
			int palo = "pcdt".indexOf(p);  //posición de la letra: p=0, c=1, d=2, t=3
			l.add(new Carta(valor, palo));
		}
		return l;
	}
	
	//Evalua una mano de 7 cartas y ve si la jugada es la esperada
	static void probar(String texto, String esperado) {
		int p = Evaluador_de_manos.mejorMano(mano(texto));
		String obtenido = Evaluador_de_manos.nombre(p);
		
		String estado;
		if(obtenido.equals(esperado)) {
			estado = "OK";
		}else {
			estado = "FALLO";
		}
		System.out.println(estado + " " + texto + " -> " + obtenido);
	}
	
	public static void main(String[] args) {
		
		// -- 1.Repartimos 7 cartas al azar y vemos qué juagada sale
		Baraja b = new Baraja();
		System.out.println("Reparto de 7 cartas: ");
		List<Carta> siete = new ArrayList<>();
		for(int i = 0; i < 7; i++) {
			siete.add(b.sacar());
		}
		System.out.println(siete + " -> " + Evaluador_de_manos.nombre(Evaluador_de_manos.mejorMano(siete)));
		System.out.println("Quedan en la baraja: " + b.quedan());      //tendrían que quedar 45
		
		
		// -- 2.Pruebo el evaluador con una mano conocida de cada jugada
		probar("Ap Kp Qp Jp 10p 2d 3t", "Escalera real");
        probar("9p Kp Qp Jp 10p 2d 3t", "Escalera de color");
        probar("9c 9d 9p 9t Kd 2p 3p", "Póker");
        probar("Kc Kd Kp 4t 4d 2p 7c", "Full house");
        probar("2c 7c 9c Jc Kc 3p 4d", "Color");
        probar("5d 6t 7c 8p 9d Kt 2c", "Escalera");
        probar("Ad 2t 3c 4p 5d Kt 9c", "Escalera");  // la del As al 5
        probar("Qc Qd Qp 3t 8d 2p 7c", "Trío");
        probar("Jc Jd 4p 4t 8d 2p 7c", "Doble pareja");
        probar("10c 10d 4p 6t 8d 2p Ac", "Pareja");
        probar("Ac Jd 4p 6t 8d 2p 9c", "Carta alta");
        
        // -- 3.También los desempates
        int a = Evaluador_de_manos.mejorMano(mano("Ac Ad 4p 6t 8d 2p 9c"));  //pareja ases
        int k = Evaluador_de_manos.mejorMano(mano("Kc Kd 4p 6t 8d 2p 9c"));  //pareja reyes
        String resultado;
        if(a > k) {
        	resultado = "OK ";
        }else {
        	resultado = "FALLO ";
        }
        System.out.println(resultado + "pareja de ases gana a pareja de reyes");
        
        int e6 = Evaluador_de_manos.mejorMano(mano("2c 3d 4c 5p 6d Kt 9c"));  //escalera hasta el 6
        int e5 = Evaluador_de_manos.mejorMano(mano("Ac 2d 3c 4p 5d Kt 9c"));  //escalera hasta el 5
        String resultado2;
        if(e6 > e5) {
        	resultado2 = "OK ";
        }else {
        	resultado2 = "FALLO ";
        }
        System.out.println(resultado2 + "escalera 2-6 gana a escalera A-5");
        
        int f1 = Evaluador_de_manos.mejorMano(mano("Kc Kd Kp 4t 4d 2p 7c"));  //full de reyes con cuatros
        int f2 = Evaluador_de_manos.mejorMano(mano("Qc Qd Qp Ap Ad 2p 7c"));  //full de damas con ases
        String resultado3;
        if(f1 > f2) {
        	resultado3 = "OK ";
        }else {
        	resultado3 = "FALLO ";
        }
        System.out.println(resultado3 + "full de reyes gana a full de damas");
		
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
