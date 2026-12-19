package fr.miage.skull.client.modele;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public class SessionModele {

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private Session session;

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public Session getSession() {
        return session;
    }

    public void setSession(Session session) {
        Session ancienne = this.session;
        this.session = session;
        support.firePropertyChange("session", ancienne, session);
    }

    public void deconnecter() {
        setSession(null);
    }
}
