package com.vailor.kingdom.domain.person;

/** What someone is called: a given name, and a byname for telling two people apart. */
public record PersonName(String given, String byname) {
	public String full() {
		return byname.isEmpty() ? given : given + " " + byname;
	}
}
