package lk.timbertrack.core.web;

import jakarta.validation.groups.Default;

/** Validation group for POST (create). Extends Default, so the normal checks run too. */
public interface OnCreate extends Default {
}
