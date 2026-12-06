package modelo;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;



//Esta clase es como una "foto" que el servidor manda a cada jugador cada vez que algo cambia
//cada jugador recibe su foto -> ve sus cartas pero no las de los demás (salvo al enseñar al final)
public class EstadoMesa implements Serializable{
	private static final long serialVersionUID = 1L;
	
	//Lo que se ve de cada jugador sentdo en la mesa
	public static class infoJugador implements Serializable{
		private static final long serialVersionUID = 1L;
		public String nombre;
		public int fichas;             //fichas que le quedan
		public int apuesta;			   //lo que ha apostado en la ronda actual
		public boolean retirado;       //se ha retirado de la mano o no tiene fichas
		public boolean esSuTurno;
		public List<Carta> cartas;     //sus dos cartas
	}
	
	public List<infoJugador> jugadores = new ArrayList<>();
	public List<Carta> comunes = new ArrayList<>();
	public int bote;
	public String fase;           //esperando, preflop, flop, turn, river, fin
	public String mensaje;        //descripción de lo último que ha pasado
	public int miPosicion;        //qué jugador de la lista soy yo
	public int paraIgualar;       //cúanto me falta para igualar la apuesta más alta
	public boolean puedoSubir;    //es false si ya he subido en la fase
	public int segundos;          //timepo que le queda al que tiene el turno

}
