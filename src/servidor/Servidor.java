package servidor;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

//Servidor con pool + un hilo por jugador
//Hay una mesa compartida para todos los jugadores
public class Servidor {
	public static final int puerto = 7777;
	
	public static void main(String[] args) {
		Mesa mesa = new Mesa();
		ExecutorService pool = Executors.newCachedThreadPool();
		pool.execute(() -> {   //este es el hilo del reloj, avisa cada segundo a la mesa
			while(true) {
				try {
					Thread.sleep(1000);
				}catch (InterruptedException e) {  //la excepción puesta salia recomendada con el tabulador
					return;
				}
				mesa.pasaElTiempo();
			}
		});
		try(ServerSocket ss = new ServerSocket(puerto)){
			System.out.println("Servidor de póker en el puerto " + puerto);
			while(true) {
				Socket s = ss.accept();
				s.setTcpNoDelay(true);     //enviar cada mensaje al momento, sin esperar a juntar varios
				pool.execute(new AtenderJugador(s, mesa));
			}
		}catch(IOException e) {
			e.printStackTrace();
		}finally {
			pool.shutdown();
		}
	}
}
