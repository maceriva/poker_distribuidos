package modelo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

//Las 52 cartas del póker barajadas
//Se usa: se crea una baraja nueva en cada mano y se van sacando cartas con sacar()
//No es serializable porque nunca sale del servidor: solo se envían las cartas repartidas
public class Baraja {
	private final List<Carta> cartas = new ArrayList<>();
	
	//Constructor: crea las 52 cartas y las baraja
	public Baraja() {
		for(int palo = 0; palo < 4; palo++) {
			for(int valor = 2; valor <= 14; valor++) {
				cartas.add(new Carta(valor, palo));
			}
		}
		Collections.shuffle(cartas);
	}
	
	//sacamos la carta de arriba de la baraja y la devolvemos
	//con remove() se quita de la lista para no repartir la misma carta 2 veces
	public Carta sacar() {
		return cartas.remove(cartas.size() - 1);
	}
	
	//dev cuantas cartas quedan en la baraja
	public int quedan() {
		return cartas.size();
	}
}
