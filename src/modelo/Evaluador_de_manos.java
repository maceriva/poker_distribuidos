package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//Evalúa las manos de poker. La puntuación es un int, cuánto más alta, mejor mano (comparamos 2 num)
//puntuación = categoría (0 al 8) y después las cartas que desempatan, en base 15
public class Evaluador_de_manos {
	public static final String[] categorias= {"Carta alta", "Pareja", "Doble pareja", "Trío", "Escalera", "Color", "Full house", "Póker", "Escalera de color"};
	//nombres de las cartas para los mensajes
	private static final String[] singular = {"", "", "2", "3", "4", "5", "6", "7", "8", "9", "10", "jota", "reina", "rey", "as"};
	private static final String[] plural = {"", "", "doses", "treses", "cuatros", "cincos", "seises", "sietes", "ochos", "nueves", "dieces", "jotas", "reinas", "reyes", "ases"}; 
	
	//la base se va a usar para los desempates, multiplicar la categoría por 15^5=759375 la pone por delante de todas las demás
	private static final int BASE = 15*15*15*15*15;
	
	//la mejor mano es la mejor combinación de las 7 cartas (2 en mano y 5 en la mesa)
	public static int mejorMano(List<Carta> siete) {
		int mejor = -1;
		for(int i = 0; i < siete.size(); i++) {                //1ª carta quitada
			for(int j = i + 1; j < siete.size(); j++) {        //2ª carta qitada
				List<Carta> cinco = new ArrayList<>(siete);
				cinco.remove(j);
				cinco.remove(i);
				mejor = Math.max(mejor, evaluar(cinco));       //me quedo con la mejor puntuación
			}
		}
		return mejor;
	}
	
	public static String nombre(int puntuacion) {
		if(puntuacion == 8 * BASE + 14 * 15 * 15 * 15 *15) {
			return "Escalera real";
		}
		return categorias[puntuacion/BASE];
	}
	
	//nombre con detalle: saldrá enla interfaz para decir que mano ha ganado a cual
	public static String nombreLargo(int puntuacion) {
		int categoria = puntuacion / BASE;
		int primera = (puntuacion / (15*15*15*15)) % 15; //1ª carta del desempate
		int segunda = (puntuacion / (15*15*15)) % 15;   //2ª carta del desempate
		if(categoria == 0) return "Carta alta (" + singular[primera] + ")";
		if(categoria == 1) return "Pareja de " + plural[primera];
		if(categoria == 2) return "Doble pareja de " + plural[primera] + " y " + plural[segunda];
		if(categoria == 3) return "Trío de " + plural[primera];
		if(categoria == 4) return "Escalera al " + singular[primera];
		if(categoria == 5) return "Color al " + singular[primera];
		if(categoria == 6) return "Full de " + plural[primera] + " y " + plural[segunda];
		if(categoria == 7) return "Póker de " + plural[primera];
		if(primera == 14) return "Escalera real";
		return "Escalera de color al " + singular[primera];
	}
	
	//devuelve la puntuación de 5 cartas
	public static int evaluar(List<Carta> cinco) {
		//1. cuento cuantas veces aparece cada valor
		int[] cuenta = new int[15];
		for(Carta c : cinco) {
			cuenta[c.getValor()]++;
		}
		
		//2. Listo los valores ordenados para el desempate
		//primero los que mas se repiten y para desempatar -> el mas alto
		List<Integer> orden = new ArrayList<>();
		for(int rep = 4; rep >= 1; rep--) {         //de 4 repes (poker) a cartas sueltas
			for(int v = 14; v >= 2; v--) {          //del As al 2
				if(cuenta[v] == rep) orden.add(v);
			}
		}
		
		//3. Veo si es color (5 cartas del mismo palo)
		boolean color = true;
		for(Carta c : cinco) {
			if(c.getPalo() != cinco.get(0).getPalo()) color = false;
		}
		
		//4. Veo si es escalera (5 valores seguidos de menor a mayor)
		int cartaAlta = 0;
		if(orden.size() == 5) { //son seguidos si alto - bajo = 4
			if(orden.get(0) - orden.get(4) == 4) cartaAlta = orden.get(0);
			else if(orden.get(0) == 14 && orden.get(1) == 5) cartaAlta = 5;  //caso de A-2-3-4-5
		}
		
		//5. Decido la categoría
		//primera = valor más repetido, segunda = veces que sale el segundo
		int primera = cuenta[orden.get(0)];
		int segunda = orden.size() > 1 ? cuenta[orden.get(1)] : 0;
		int categoria;
		
		//El orden de los if importa aquí pq tengo que comprobar de la mejor juagada a la peor
		if(cartaAlta > 0 && color) categoria = 8;               //escalera de color
		else if(primera == 4) categoria = 7;                    //póker
		else if(primera == 3 && segunda == 2) categoria = 6;    //full house
		else if(color) categoria = 5;                           //color
		else if(cartaAlta > 0) categoria = 4;                   //escalera
		else if(primera == 3) categoria = 3;                     //trío
		else if(primera == 2 && segunda == 2) categoria = 2;    //doble pareja
		else if(primera == 2) categoria = 1;                    //pareja
		else categoria = 0;                                     //carta alta (nada)
		
		//6. Calculamos la puntuación final
		//en una escalera solo importa la carta más alta, lista para desempate -> [alta, 0,0,0,0]
		if(cartaAlta > 0) {
			orden = new ArrayList<>(Collections.nCopies(5, 0));
			orden.set(0, cartaAlta);
		}
		
		int desempate = 0;
		for(int i = 0; i < 5; i++) {
			desempate = desempate * 15 + (i < orden.size() ? orden.get(i) : 0);
		}
		
		//la categoria delante 
		return categoria * BASE + desempate;
 	}

	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
