package xml;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import compartido.InfoFichero;

public class InventarioXml {

	private InventarioXml() { }
	public static void guardarEnArchivo(List<InfoFichero> ficheros, File destino) {
		try {
			DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
			DocumentBuilder db = dbf.newDocumentBuilder();
			Document doc = db.newDocument();
			
			Element raiz = doc.createElement("inventario");
			doc.appendChild(raiz);
			
			for(InfoFichero info: ficheros) {
				Element fich = doc.createElement("fichero");
				
				Element nombre = doc.createElement("nombre");
				nombre.setTextContent(info.getNombre());
				fich.appendChild(nombre);
				
				Element tamano = doc.createElement("tamano");
				tamano.setTextContent(Long.toString(info.getTamano()));
				fich.appendChild(tamano);
				
				Element fecha = doc.createElement("fecha");
				fecha.setTextContent(Long.toString(info.getFecha()));
				fich.appendChild(fecha);
				
				Element hash = doc.createElement("hash");
				hash.setTextContent(info.getHash() != null ? info.getHash() : "");
				fich.appendChild(hash);
				
				raiz.appendChild(fich);
			}
			
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer t = tf.newTransformer();
			t.setOutputProperty(OutputKeys.INDENT, "yes");
			
			DOMSource source = new DOMSource(doc);
			StreamResult result = new StreamResult(destino);
			t.transform(source, result);
			
		} catch (ParserConfigurationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerConfigurationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}
	
	public static List<InfoFichero> leerDesdeArchivo(File origen) throws IOException{
		List<InfoFichero> lista = new ArrayList<>();
		if(origen == null || !origen.isFile()) {
			return lista;
		}
		try {
			DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
			DocumentBuilder db = dbf.newDocumentBuilder();
			Document doc = db.parse(origen);
			doc.getDocumentElement().normalize();
			NodeList nodos = doc.getElementsByTagName("fichero");
			
			for(int i=0; i<nodos.getLength();i++) {
				Node nodo = nodos.item(i);
				if(nodo.getNodeType() == Node.ELEMENT_NODE) {
					Element e = (Element) nodo;
					String nombre = textoElemento(e, "nombre");
					long tamano = Long.parseLong(textoElemento(e, "tamano"));
					long fecha = Long.parseLong(textoElemento(e, "fecha"));
					String hash = textoElemento(e, "hash");
					
					lista.add(new InfoFichero(nombre, tamano, fecha, hash));
				
				}
			}
			return lista;
		}catch ( ParserConfigurationException | SAXException | NumberFormatException e) {
			throw new IOException("Error al leer el XML de inventario: " + origen.getName());
		}
		
	}
	
	
	private static String textoElemento(Element padre, String etiqueta) {
		NodeList hijos = padre.getElementsByTagName(etiqueta);
		if(hijos.getLength() == 0 || hijos.item(0).getTextContent() == null) {
			return "";
		}
		return hijos.item(0).getTextContent().trim();
	}
}
