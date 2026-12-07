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
	public static final int tiempoTurno = 40; //seg que tiene cada jugador para hablar
	int segundos = 0;  //lo que le queda al jugador que tiene el turno
	int pausa = 0;   //para que se vean las fichas apostadas en cada ronda
	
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
		}else if(accion.startsWith("SUBIR")) {
			if(subidaHecha) {
				mensaje = "Ya se ha subido en esta fase: solo puedes pasar/igualar/all-in o retirarte";
				enviarEstado();
				return;
			}
			
			//si por ejemplo llega "SUBIR 150", se sube lo mínimo
			int cantidad;
			try {
				cantidad = Integer.parseInt(accion.substring(5).trim());
			}catch(NumberFormatException e) {
				cantidad = subida;
			}
			if(cantidad < subida) {
				cantidad = subida;   //nunca menos del mínimo
			}
			apostar(j, apuestaMaxima - j.apuesta + cantidad);  //sino le llega, apostar lo deja
			subidaHecha = true;
			for(Jugador otro : jugadores) {   //lo demás vuelven a hablar
				otro.haActuado = false;
			}
			if(j.fichas == 0) {
				mensaje = j.nombre + " va all-in";
			}else {
				mensaje = j.nombre + " sube " + cantidad;
			}
		}else if(accion.equals("ALLIN")) {
			if(j.fichas == 0) {
				return;
			}
			int antes = apuestaMaxima;
			int cantidad = j.fichas;
			apostar(j, cantidad);
			if(apuestaMaxima > antes) {     //si ha puesto mas que nadie es una subida
				 subidaHecha = true;
				 for(Jugador otro : jugadores) {
					 otro.haActuado = false;
				 }
			}
			mensaje = j.nombre + " va all-in con " + cantidad;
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
		if(pausa > 0) {
			pausa--;
			if(pausa == 0) {
				siguienteFase();
				enviarEstado();
			}
			return;
		}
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
			 j.metido = 0;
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
		 j.metido += c;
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
			 if(apuestaMaxima == 0) {
				 siguienteFase();
			 }else {
				 turno = -1;   //no se habla en la pausa
				 pausa = 2;    //pausa de 2 segundos
			 }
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
	 
	 //método final de la mano, se reparte el bote según la partida por capas
	 //cada capa solo la pueden ganar los que han metido al menos esa cantidad
	 //asi el que va allin no puede ganar menos fichas de las que le corresponden
	 
	 private void ensenarManos() {
		 //puntuacion de cada jugador que sigue en la mano
		 int[] puntos = new int[jugadores.size()];
		 for(int i = 0; i < jugadores.size(); i++) {
			 Jugador j = jugadores.get(i);
			 if(j.retirado) {
				 puntos[i] = -1;
			 }else {
				 List<Carta> siete = new ArrayList<>(j.cartas);
				 siete.addAll(comunes);
				 puntos[i] = Evaluador_de_manos.mejorMano(siete);
			 }
		 }
		 
		 mensaje = "";
		 List<Jugador> ganadores = new ArrayList<>();
		 while(true) {
			 //la capa llega hasta lo que ha metido el que menos ha metido
			 int nivel = Integer.MAX_VALUE;
			 for(Jugador j : jugadores) {
				 if(!j.retirado && j.metido > 0 && j.metido < nivel) {
					 nivel = j.metido;
				 }
			 }
			 if(nivel == Integer.MAX_VALUE) break;    //ya no queda nada que repartir
			 
			 //quien gana esta capa (mejor jugada entre los que han llegado aquí)
			 int mejor = -1;
			 ganadores.clear();
			 for(int i = 0; i < jugadores.size(); i++) {
				 Jugador j = jugadores.get(i);
				 if(j.retirado || j.metido < nivel) continue;
				 if(puntos[i] > mejor) {
					 mejor = puntos[i];
					 ganadores.clear();
					 ganadores.add(j);
				 }else if(puntos[i] == mejor) {
					 ganadores.add(j);
				 }
			 }
			 
			 //se juntan la fichas de la capa (tmb retirados)
			 int capa = 0;
			 for(Jugador j : jugadores) {
				 int c = Math.min(j.metido, nivel);
				 capa += c;
				 j.metido -= c;
			 }
			 repartir(capa, ganadores, mejor);
		 }
		 
		 //los ganadores se llevan lo que sobra
		 int sobra = 0;
		 for(Jugador j : jugadores) {
			 sobra += j.metido;
			 j.metido = 0;
		 }
		 if(sobra > 0) ganadores.get(0).fichas += sobra;
		 
		 mensaje += "\n" + comparacion(puntos);    //qué jugada ha ganado a cuál
		 terminarMano();
	 }
	 
	 //método que compara qué jugada ha ganado a quien (la ganadora vs 2ª mejor)
	 private String comparacion(int[] puntos) {
		 int mejor = -1;
		 for(int p : puntos) {
			 if(p>mejor) mejor = p;
		 }
		 int segunda = -1;  //la mejor de las que han perdido
		 for(int p : puntos) {
			 if(p < mejor && p > segunda) segunda = p;
		 }
		 String texto = Evaluador_de_manos.nombreLargo(mejor) + " (" + quienes(puntos, mejor) + ")";
		 if(segunda == -1) {
			 return "Empate: " + texto;  //todos tenían la misma jugada
		 }
		 String gana = " gana a ";
		 if(Evaluador_de_manos.nombreLargo(mejor).equals(Evaluador_de_manos.nombreLargo(segunda))) {
			 gana = " gana por desempate a ";   //misma jugada, gana por las otras cartas
		 }
		 return texto + gana + Evaluador_de_manos.nombreLargo(segunda) + " (" + quienes(puntos, segunda) + ")";
	 }
	 
	 //nombres de los jugadores con esa puntuacion
	 private String quienes(int[] puntos, int valor) {
		 String nombres = "";
		 for(int i = 0; i < jugadores.size(); i++) {
			 if(puntos[i] == valor) {
				 if(!nombres.isEmpty()) {
					 nombres += " y ";
				 }
				 nombres += jugadores.get(i).nombre;
			 }
		 }
		 return nombres;
	 }
	 
	 
	 //método que reparte una capa del bote entre los ganadores (si no es exacto,
	 //el resto para el primero
	 private void repartir(int capa, List<Jugador> ganadores, int puntos) {
		 int parte = capa / ganadores.size();
		 String nombres = "";
		 for(Jugador g : ganadores) {
			 g.fichas += parte;
			 if(nombres.isEmpty()) {
				 nombres = g.nombre;
			 }else {
				 nombres += " y " + g.nombre;
			 }
		 }
		 ganadores.get(0).fichas += capa % ganadores.size();
		 mensaje += nombres + " gana " + parte + ". ";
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
					 //cambio la primera linea (quien ganó) pero dejo la 2ª
					 String[] lineas = mensaje.split("\n");
					 mensaje = "¡" + j.nombre + " gana la partida!";
					 if(lineas.length > 1) {
						 mensaje += "\n" + lineas[1];
					 }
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
