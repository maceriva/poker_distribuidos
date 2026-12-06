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
		
		String host = JOptionPane.showInputDialog(null, "Servidor:", "localhost");
		if(host == null || host.trim().isEmpty()) return;
		
		try {
			Socket s = new Socket(host.trim(), Servidor.puerto);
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
		}catch(IOException e) {
			JOptionPane.showMessageDialog(null, "No se puede conectar con el servidor " + host);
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
