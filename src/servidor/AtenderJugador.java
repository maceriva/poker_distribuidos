package servidor;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

//hilo que se encarga de atender a un jugador
//las respuestas (estadoMesa) las manda la propia mesa
public class AtenderJugador implements Runnable{
	private final Socket s;
	private final Mesa mesa;
	
	public AtenderJugador(Socket s, Mesa mesa) {
		this.s = s;
		this.mesa = mesa;
	}
	
	public void run() {
		Jugador j = null;
		try(Socket sock = s;
			ObjectOutputStream out = new ObjectOutputStream(sock.getOutputStream());
			ObjectInputStream in = new ObjectInputStream(sock.getInputStream())){
			
			String nombre = (String) in.readObject();
			j = new Jugador(nombre, out);
			if(!mesa.unirse(j)) {
				out.writeObject("La mesa está llena o la partida ya ha empezado");
				out.flush();
				return;
			}
			while(true) {
				String accion = (String) in.readObject();   //espera la siguiente accion del jugador
				mesa.accion(j, accion);
			}
		}catch(IOException | ClassNotFoundException e) {
			//el cliente se ha desconectado o ha fallado la conexión
		}finally {
			if(j != null) mesa.salir(j);
		}
	}
}
