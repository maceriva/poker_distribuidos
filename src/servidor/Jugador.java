package servidor;

import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.List;

import modelo.Carta;

//todo lo que un servidor sabe de un jugador, incluido el stream para mandarle el estado
public class Jugador {
	String nombre;
	ObjectOutputStream out;                    //para enviarle su estadoMesa
	int fichas = 1000;						   //fichas del inicio
	List<Carta> cartas = new ArrayList<>();
	int apuesta = 0;                           //lo que ha apostado en la fase 
	boolean retirado = false;                  //se ha retirado de esta mano
	boolean haActuado = false;				   //ya ha hablado en esta fase
	int metido = 0;                            //todo lo que se ha metido en el bote en esta mano
	
	//constructor
	Jugador(String nombre, ObjectOutputStream out){
		this.nombre = nombre;
		this.out = out;
	}
}
