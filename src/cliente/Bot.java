package cliente;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import modelo.Carta;
import modelo.EstadoMesa;
import modelo.Evaluador_de_manos;
import servidor.Mesa;
import servidor.Servidor;

//clase del jugador automático, se conecta al servidor como un jugador más
//y cuando le toca intenta decicdir de la mejor manera posible
//(tampoco va a jugar como un pro)
public class Bot implements Runnable{
	private static final int BASE = 15*15*15*15*15;
	private final String nombre;
	private final Random azar = new Random();  
	private ObjectOutputStream out;
	
	public Bot(String nombre) {
		this.nombre = nombre;
	}
	
	public void run() {
		try(Socket s = new Socket("localhost", Servidor.puerto)){
			s.setTcpNoDelay(true);
			out = new ObjectOutputStream(s.getOutputStream());
			ObjectInputStream in = new ObjectInputStream(s.getInputStream());
			out.writeObject(nombre);
			out.flush();
			
			while(true) {
				Object o = in.readObject();
				if(!(o instanceof EstadoMesa)) return;       //si la mes llena bot no juega
				EstadoMesa e = (EstadoMesa) o;
				EstadoMesa.infoJugador yo = e.jugadores.get(e.miPosicion);
				//solo hace algo cuando empieza su turno
				if(yo.esSuTurno && e.segundos == Mesa.tiempoTurno) {
					Thread.sleep(800 + azar.nextInt(1500));    //para hacer como que piensa un rato
					out.writeObject(decidir(e, yo));
					out.flush();
				}
			}
		}catch(IOException | ClassNotFoundException | InterruptedException e) {
			e.printStackTrace();
		}
	}
	
	//método que elige la acción a hacer según la mano
	private String decidir(EstadoMesa e, EstadoMesa.infoJugador yo) {
		int fuerza = fuerza(yo.cartas, e.comunes);   //0-mala 1-normal 2-buena 3-muy buena
		int falta = e.paraIgualar;
		double suerte = azar.nextDouble();  //entre 0 y 1
		
		if(fuerza == 3) {
			if(suerte < 0.25) return "ALLIN";
			if(e.puedoSubir) {
				return "SUBIR " + (40+azar.nextInt(5)*20);   //sube entre 40 y 120 fichas
			}
			return "PASAR";
		}
		if(fuerza == 2) {
			if(e.puedoSubir && suerte < 0.4) {
				return "SUBIR " + (20+azar.nextInt(3)*20);  //entre 20 y 60
			}
			return "PASAR";
		}
		if(fuerza==1) {
			if(falta > yo.fichas/4) {
				return "RETIRARSE";
			}
			return "PASAR";
		}
		//con un mano mala: si es gratis pasa, si cuenta poco a veces iguala y alguna vez vade farol
		if(falta == 0) return "PASAR";
		if(falta <= 20 && suerte < 0.6) return "PASAR";
		if(e.puedoSubir && suerte > 0.95) return "SUBIR 60";
		return "RETIRARSE";
	}
	
	//fuerzaa de la mano de 0 a 3
	private int fuerza(List<Carta> mias, List<Carta> comunes) {
		if(comunes.isEmpty()) {                                   //preflop: solo cuento mis dos cartas
			int a = mias.get(0).getValor();
			int b = mias.get(1).getValor();
			if(a == b && a >= 10) return 3;              //pareja alta
			if(a == b || (a>=11 && b>=11)) return 2;     //pareja o dos figuras
			if(a>=10 || b>=10) return 1;                 //alguna carta alta
			return 0;
		}
		List<Carta> todas = new ArrayList<>(mias);
		todas.addAll(comunes);
		int categoria = mejorDe(todas)/BASE;
		if(categoria >= 4) return 3;   //escalera o mejor
		if(categoria >= 2) return 2;   //doble pareja o trio
		if(categoria >= 1) return 1;   //pareja
		return 0;
	}
	
	//el método elige 5 de 7 cartas para jugar con ellas
	private int mejorDe(List<Carta> cartas) {
		if(cartas.size() == 5) return Evaluador_de_manos.evaluar(cartas);
		if(cartas.size() == 7) return Evaluador_de_manos.mejorMano(cartas);
		int mejor = -1;
		for(int i = 0; i < cartas.size(); i++) {   //6 cartas quito una cada vez
			List<Carta> cinco = new ArrayList<>(cartas);
			cinco.remove(i);
			mejor = Math.max(mejor, Evaluador_de_manos.evaluar(cinco));
		}
		return mejor;
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
