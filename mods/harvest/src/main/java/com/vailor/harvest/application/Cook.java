package com.vailor.harvest.application;

import com.vailor.harvest.domain.cooking.Cookbook;

/** Someone who keeps a cookbook. */
public interface Cook {
	Cookbook cookbook();

	void remember(Cookbook cookbook);
}
