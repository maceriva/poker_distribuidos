package modelo;

import java.io.Serializable;

//una carta de la baraja francesa cuyo valor va del 2 al 14 y el palo
public class Carta implements Serializable{
	//nº de versión de la clase para la serialización, esto es de la practica1
	private static final long serialVersionUID = 1L;
	
	//Palos: 0=picas, 1=corazones, 2=diamantes, 3=tréboles
	public static final String[] PALOS = {"♠", "♥", "♦", "♣"};
	private static final String[] NOMBRES = {"", "", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K", "A"};
	private final int valor;
	private final int palo;
	
	//Constructor
	public Carta(int valor, int palo) {
		this.valor = valor;
		this.palo = palo;
	}
	
	//Getters
	public int getValor() {return valor;}
	public int getPalo() {return palo;}
	
	//dice si la carta es roja (se usará después para pintar de rojo o negro)
	public boolean esRoja() {return palo == 1 || palo == 2;}
	
	//estos dos getters vendrán bien luego para dibujar cada cosa en su sitio
	public String getNombreValor() {return NOMBRES[valor];}
	public String getSimboloPalo() {return PALOS[palo];}
	
	//para mostrar la carta al imprimirla
	@Override
	public String toString() {
		return NOMBRES[valor] + PALOS[palo];
	}
	
	
}
