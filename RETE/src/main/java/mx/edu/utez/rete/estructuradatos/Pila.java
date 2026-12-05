package mx.edu.utez.rete.estructuradatos;

import java.util.ArrayList;
import java.util.List;

public class Pila<T> {

    private Nodo<T> cima;
    private int tamanio;

    public Pila() {
        this.cima = null;
        this.tamanio = 0;
    }

    // Inserta un elemento en la pila con orden LIFO
    public void push(T dato) {
        Nodo<T> nuevo = new Nodo<>(dato);
        nuevo.setSiguiente(cima);
        cima = nuevo;
        tamanio++;
    }

    // Saca y devuelve el elemento de la cima de la pila
    public T pop() {
        if (cima == null) return null;
        T dato = cima.getDato();
        cima = cima.getSiguiente();
        tamanio--;
        return dato;
    }

    public T peek() {
        return (cima != null) ? cima.getDato() : null;
    }

    public boolean estaVacia() {
        return cima == null;
    }

    public int getTamanio() {
        return tamanio;
    }

    public List<T> toList() {

        List<T> lista = new ArrayList<>();
        Nodo<T> actual = cima;

        while (actual != null) {
            lista.add(actual.getDato());
            actual = actual.getSiguiente();
        }

        return lista;
    }

}