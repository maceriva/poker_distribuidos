package cliente;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import modelo.EstadoMesa;
import servidor.Servidor;

//este es el cliente con la interfaz grafica
//parecido al de la consola pero este:
//- nombre y servidor se piden con ventanas
//- el hilo que recibe pasa el estado de la ventana
//- las acciones las mandan los botones
public class ClienteGUI {
	private ObjectOutputStream out;
	
	public static void main(String[] args) {
		new ClienteGUI().iniciar();
	}
	
	private void iniciar() {
		String nombre = JOptionPane.showInputDialog(null, "Tu nombre:", "Póker", JOptionPane.QUESTION_MESSAGE);
		if(nombre == null || nombre.trim().isEmpty()) return;
		
		//menú de inicio: jugar contra otros o contra la máquina
		String[] modos = {"Jugar en local", "Jugar contra la máquina"};
		int modo = JOptionPane.showOptionDialog(null, "¿Cómo quieres jugar?", "Póker", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, modos, modos[0]);
		if(modo == -1) return;  //por si cierra la ventana
		
		String host;
		int numBots = 0;
		if(modo == 0) {
			host = JOptionPane.showInputDialog(null, "IP del servidor:", "localhost");
			if(host == null || host.trim().isEmpty()) return;
		}else {
			String[] cuantos = {"1 bot", "2 bots", "3 bots"};
			int elegido = JOptionPane.showOptionDialog(null, "¿Contra cuántos bots?", "Póker", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, cuantos, cuantos[0]);
			if(elegido == -1) return;
			numBots = elegido + 1;
			host = "localhost";
			
			//el servidor se arranca dentro de este mismo programa, en otro hilo
			Thread hiloServidor = new Thread(() -> Servidor.main(null));
			hiloServidor.setDaemon(true);
			hiloServidor.start();
		}
		
		try {
			Socket s = conectar(host.trim());
			s.setTcpNoDelay(true);
			out = new ObjectOutputStream(s.getOutputStream());
			ObjectInputStream in = new ObjectInputStream(s.getInputStream());
			out.writeObject(nombre.trim());
			out.flush();
			
			VentanaPoker ventana = new VentanaPoker(nombre.trim(), this);
			ventana.setVisible(true);
			
			//hilo que recibe cada estado y se lo pasa a la ventana
			Thread receptor = new Thread(() -> {
				try {
					while(true) {
						Object o = in.readObject();
						if(o instanceof EstadoMesa) {
							EstadoMesa e = (EstadoMesa) o;
							//Swing solo puede tocar su hilo -> lo hace invokeLater
							SwingUtilities.invokeLater(() -> ventana.actualizar(e));
						}else {
							SwingUtilities.invokeLater(() -> {
								JOptionPane.showMessageDialog(ventana, o.toString());
								System.exit(0);
							});
						}
					}
				}catch(IOException | ClassNotFoundException e) {
					SwingUtilities.invokeLater(() -> {
						JOptionPane.showMessageDialog(ventana, "Se ha perdido la conexión con el servidor");
						System.exit(0);
					});
				}
			});
			receptor.setDaemon(true);
			receptor.start();
			
			//los bots se conectan después de mí
			for(int i = 1; i <= numBots; i++) {
				Thread bot = new Thread(new Bot("Bot " + i));
				bot.setDaemon(true);
				bot.start();
			}
		}catch(IOException e) {
			JOptionPane.showMessageDialog(null, "No se puede conectar con el servidor " + host);
		}
	}
	
	//intenta arrancar varias veces (si juego con bots puede tardar un poco en arrancar) -> probado
	private Socket conectar(String host) throws IOException{
		for(int intento = 1; ; intento++) {
			try {
				return new Socket(host, Servidor.puerto);
			}catch(IOException e) {
				if(intento == 20) throw e;   //si a los 2 segundos no conecta -> error
				try {
					Thread.sleep(100);
				}catch(InterruptedException e1) {
					e1.printStackTrace();
				}
			}
		}
	}
	
	public void enviar(String accion) {
		try {
			out.writeObject(accion);
			out.flush();
		}catch(IOException e) {
			JOptionPane.showMessageDialog(null, "Error al enviar: " + e.getMessage());
		}
	}
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
	
}
