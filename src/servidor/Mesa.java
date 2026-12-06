package servidor;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import modelo.Baraja;
import modelo.Carta;
import modelo.EstadoMesa;
import modelo.Evaluador_de_manos;

// esta clase va a ser compartida por todos los hilos (jugadores), por eso,
//todos los métodos son públicos y sinchronyzed
//después de cada cambio se llama a la función enviarEstado() para que todos vean la mesa actualizada

public class Mesa {
	static final int max_jugadores = 4;
	static final int ciegaP = 10;
	static final int ciegaG = 20;
	static final int subida = 20;
	static final int tiempoTurno = 40; //seg que tiene cada jugador para hablar
	int segundos = 0;  //lo que le queda al jugador que tiene el turno
	
	List<Jugador> jugadores = new ArrayList<>();
	Baraja baraja;
	List<Carta> comunes = new ArrayList<>();
	int bote = 0;
	String fase = "ESPERANDO...";	
	String mensaje = "Esperando jugadores...";
	int turno = -1;                     //pos del jugador que tiene que hablar
	int dealer = -1;                    //pos del que reparte (va rotando)
	int apuestaMaxima = 0;	            
	boolean subidaHecha = false;		//solo 1 subida por fase
	boolean ensenarCartas = false;     //mostrar todas las cartas

	
	// ------ [ENTRAR Y SALIR] ------
	
	public synchronized boolean unirse(Jugador j) {
		if(!fase.equals("ESPERANDO...") || jugadores.size() == max_jugadores) return false;
		jugadores.add(j);
		mensaje = j.nombre + " se ha sentado. Pulsa EMPEZAR cuando estés listo.";
		enviarEstado();
		return true;
	}
	
	public synchronized void salir(Jugador j) {
		int pos = jugadores.indexOf(j);
		if(pos == -1) return;
		if(fase.equals("ESPERANDO...")) {
			jugadores.remove(j);            //antes de empezar se puede quitar
		}else {
			j.retirado = true;              //en mitad de la partida se retira y se queda sin fichas
			j.fichas = 0;
			if(turno == pos) {
				siguienteTurno();
			}
		}
		mensaje = j.nombre + " se ha ido.";
		enviarEstado();
	}
	
	// ------ [ACCIONES DE LOS JUGADORES] ------
	
	public synchronized void accion(Jugador j, String accion) {
		if(accion.equals("EMPEZAR")) {
			if((fase.equals("ESPERANDO...") || fase.equals("FIN MANO")) && conFichas() >= 2) {
				nuevaMano();
			}
			enviarEstado();
			return;
		}
		
		//las demás acciones solo valen si estamos en una fase para apostar
		if(turno != jugadores.indexOf(j) || fase.equals("ESPERANDO...") || fase.equals("FIN MANO")) {
			return;
		}
		
		if(accion.equals("PASAR")) {
			int falta = apuestaMaxima - j.apuesta;
			apostar(j, falta);
			if(falta == 0) {
				mensaje = j.nombre + " pasa";
			}else {
				mensaje = j.nombre + " iguala " + falta;
			}
		}else if(accion.equals("SUBIR")) {
			if(subidaHecha) {
				mensaje = "Ya se ha subido en esta fase: solo puedes pasar/igualar o retirarte";
				enviarEstado();
				return;
			}
			apostar(j, apuestaMaxima - j.apuesta + subida);
			subidaHecha = true;
			for(Jugador otro : jugadores) {    //los demás tienen que volver a hablar
				otro.haActuado = false;
			}
			mensaje = j.nombre + " sube " + subida;
		}else if(accion.equals("RETIRARSE")) {
			j.retirado = true;
			mensaje = j.nombre + " se retira";
		}else {
			return;
		}
		j.haActuado = true;
		siguienteTurno();
		enviarEstado();
	}
	
	//método de tiempo que tiene un turno
	//lo llama el servidor una vez por segundo
	public synchronized void pasaElTiempo() {
		if(turno == -1 || fase.equals("ESPERANDO...") || fase.equals("FIN MANO")) return;
		segundos--;
		if(segundos <= 0) {
			Jugador j = jugadores.get(turno);
			if(apuestaMaxima - j.apuesta == 0) {
				mensaje = j.nombre + " se ha quedado sin tiempo y pasa";
			}else {
				j.retirado = true;
				mensaje = j.nombre + " se ha quedado sin tiempo y se retira";
			}
			j.haActuado = true;
			siguienteTurno();
		}
		enviarEstado();  //así todos ven la cuenta atrás
	}
	
	
	// ----- [MÉTODOS DE LA MANO] ------
	 private void nuevaMano() {
		 baraja = new Baraja();
		 comunes.clear();
		 bote = 0;
		 ensenarCartas = false;
		 for(Jugador j : jugadores) {
			 j.cartas.clear();
			 j.apuesta = 0;
			 j.haActuado = false;
			 j.retirado = (j.fichas == 0);             //sin fichas = eliminado
			 if(!j.retirado) {                         //2 cartas a cada uno
				 j.cartas.add(baraja.sacar());
				 j.cartas.add(baraja.sacar());
			 }
		 }
		 dealer = siguienteActivo(dealer);
		 int pequena = siguienteActivo(dealer);
		 int grande = siguienteActivo(pequena);
		 apuestaMaxima = 0;
		 apostar(jugadores.get(pequena), ciegaP);   //apuestan obligatoriamente las ciegas
		 apostar(jugadores.get(grande), ciegaG);
		 subidaHecha = false;
		 fase = "PREFLOP";
		 turno = siguienteActivo(grande);  //empieza a hablar el de después de la ciega grande
		 segundos = tiempoTurno;
		 mensaje = "Nueva mano. Ciegas: " + jugadores.get(pequena).nombre + " (10) y " + jugadores.get(grande).nombre + " (20)";
	 }
	 
	 //método que mete fichas en el bote (si no tienes suficiente -> all in)
	 private void apostar(Jugador j, int cantidad) {
		 int c = Math.min(cantidad, j.fichas);
		 j.fichas -= c;
		 j.apuesta += c;
		 bote += c;
		 if(j.apuesta > apuestaMaxima) apuestaMaxima = j.apuesta;
	 }
	 
	 //método que decide qué pasa después de que alguien haga algo
	 private void siguienteTurno() {
		 if(enJuego() == 1) {
			 ganaUnico();
			 return;
		 }
		 if(rondaTerminada()) {
			 siguienteFase();
			 return;
		 }
		 turno = siguienteActivo(turno);
		 segundos = tiempoTurno;
	 }
	 
	 //método que acaba la fase de apuesta cuando todos han apostado o hablado
	 private boolean rondaTerminada() {
		 for(Jugador j : jugadores) {
			 if(j.retirado || j.fichas == 0) continue;   //los retirrados y all in no cuentan
			 if(!j.haActuado || j.apuesta < apuestaMaxima) return false;
		 }
		 return true;
	 }
	 
	 //método que pasa a la siguiente fase
	 private void siguienteFase() {
		 for(Jugador j : jugadores) {          //nueva fase: apuestas a 0
			 j.apuesta = 0;
			 j.haActuado = false;
		 }
		 apuestaMaxima = 0;
		 subidaHecha = false;
		 
		 if(fase.equals("PREFLOP")) {
			 fase = "FLOP";
			 for(int i = 0; i < 3; i++) {
				 comunes.add(baraja.sacar());
			 }
		 }else if(fase.equals("FLOP")) {
			 fase = "TURN";
			 comunes.add(baraja.sacar());
		 }else if(fase.equals("TURN")) {
			 fase = "RIVER";
			 comunes.add(baraja.sacar());
		 }else {                              //después del river se eneñan las manos
			 ensenarManos();
			 return;
		 }
		 turno = siguienteActivo(dealer);
		 segundos = tiempoTurno;
		 //si como mucho queda uno que pueda apostar (el resto all-in), no hay apuesta -> siguiente fase
		 if(puedenApostar() <= 1) siguienteFase();
	 }
	 
	 //método final de la mano, gana la mejor jugada y si hay empate, se reparte el bote
	 private void ensenarManos() {
		 int mejor = -1;
		 List<Jugador> ganadores = new ArrayList<>();
		 for(Jugador j : jugadores) {
			 if(j.retirado)continue;
			 List<Carta> siete = new ArrayList<>(j.cartas);
			 siete.addAll(comunes);
			 int p = Evaluador_de_manos.mejorMano(siete);
			 if(p > mejor) {
				 mejor = p;
				 ganadores.clear();
				 ganadores.add(j);
			 }else if(p == mejor) {
				 ganadores.add(j);
			 }
		 }
		 int parte = bote / ganadores.size();
		 String nombres = "";
		 for(Jugador g : ganadores) {
			 g.fichas += parte;
			 if(nombres.isEmpty()) {
				 nombres = g.nombre;
			 }else {
				 nombres += " y " + g.nombre;
			 }
		 }
		 mensaje = nombres + " gana " + parte + " con " + Evaluador_de_manos.nombre(mejor) + ". Pulsa EMPEZAR para otra mano.";
		 terminarMano();
	 }
	 
	 //método que hace ganar al unico que queda
	 private void ganaUnico() {
		 for(Jugador j : jugadores) {
			 if(!j.retirado) {
				 j.fichas += bote;
				 mensaje = j.nombre + " gana " + bote + " (los demás se han retirado). Pulse EMPEZAR para otra mano.";
			 }
		 }
		 terminarMano();
	 }
	 
	 private void terminarMano() {
		 ensenarCartas = true;
		 bote = 0;
		 fase = "FIN MANO";
		 turno = -1;
		 if(conFichas() == 1) {
			 for(Jugador j : jugadores) {
				 if(j.fichas > 0) {
					 mensaje = "¡" + j.nombre + " gana la partida!";
				 }
			 }
		 }
	 }
	 
	 
	 //método que pasa la posición en círculo a un jugador que no se ha retirado y tiene fichas
	 private int siguienteActivo(int desde) {
		 for(int k = 1; k <= jugadores.size(); k++) {
			 int i = (desde + k + jugadores.size()) % jugadores.size();
			 Jugador j = jugadores.get(i);
			 if(!j.retirado && j.fichas > 0) return i;
		 }
		 return -1;
	 }
	 
	 private int enJuego() {        //los no retirados aunque estén en all in
		 int n = 0;
		 for(Jugador j : jugadores) {
			 if(!j.retirado) n++;
		 }
		 return n;
	 }
	 
	 private int puedenApostar() {   //los no retirados y con fichas
		 int n = 0;
		 for(Jugador j : jugadores) {
			 if(!j.retirado && j.fichas > 0) n++;
		 }
		 return n;
	 }
	 
	 private int conFichas() {
		 int n = 0;
		 for(Jugador j : jugadores) {
			 if(j.fichas > 0) n++;
		 }
		 return n;
	 }
	 
	 
	 //método para enviar el estado de la mesa a todos los jugadores
	 //cada uno recibe su propia "foto" pero no ve las cartas de los demás
	 
	 private void enviarEstado() {
		 for(int i = 0; i < jugadores.size(); i++) {
			 Jugador yo = jugadores.get(i);
			 EstadoMesa estado = new EstadoMesa();
			 for(int k = 0; k < jugadores.size(); k++) {
				 Jugador j = jugadores.get(k);
				 EstadoMesa.infoJugador info = new EstadoMesa.infoJugador();
				 info.nombre = j.nombre;
				 info.fichas = j.fichas;
				 info.apuesta = j.apuesta;
				 info.retirado = j.retirado;
				 info.esSuTurno = (k == turno);
				 boolean visible = (k == i) || (ensenarCartas && !j.retirado);
				 if(visible && !j.cartas.isEmpty()) {
					 info.cartas = new ArrayList<>(j.cartas);
				 }else {
					 info.cartas = null;
				 }
				 estado.jugadores.add(info);
			 }
			 
			 estado.comunes = new ArrayList<>(comunes);
			 estado.bote = bote;
			 estado.fase = fase;
			 estado.mensaje = mensaje;
			 estado.miPosicion = i;
			 estado.paraIgualar = apuestaMaxima - yo.apuesta;
			 estado.puedoSubir = !subidaHecha;
			 estado.segundos = segundos;
			 try {
				 yo.out.reset();   //olvidar lo enviado antes (sino llegarían datos viejos)
				 yo.out.writeObject(estado);
				 yo.out.flush();
			 }catch(IOException e) {
				 // ese jugador se ha desconectado por tanto su hilo llamará a al método salir()
			 }
		 }
	 }
}
