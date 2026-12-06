import React, { useCallback, useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import PropTypes from "prop-types";

import { searchOptions } from "../utilities/menuSearch";
import { getIconNode, translateLabel } from "../utilities";
import { ANY_MODIFIERS, MENU_SEARCH_SHORTCUTS, createKeyHandler } from "../utilities/keyboard";
import useKeyboardShortcut from "../hooks/useKeyboardShortcut";
import "./AweMenuSearch.css";

// The menu collapses to the rail from this width; below it is a drawer (see AweMenu)
const RAIL_QUERY = "(min-width: 1025px)";

/**
 * Whether the search of an element is on the menu collapsed to the rail, where only its icon shows
 * @param {Element} element Element of the search
 * @returns {boolean} The menu is the rail
 */
function isOnRail(element) {
  const desktop = typeof window.matchMedia === "function" ? window.matchMedia(RAIL_QUERY).matches : true;
  return desktop && !!element?.closest(".layout-static-inactive");
}

/**
 * Menu option search (command palette).
 *
 * Renders a search toggle and, when open, a text input plus a flat list of
 * matching leaf options with their breadcrumb path. Selecting a result launches
 * that option's actions (via the injected onSelect) exactly as clicking it in
 * the menu would. Ctrl + K (or Meta + K) opens it from anywhere; with the menu collapsed to the rail the panel is an
 * overlay next to the rail. Matching, translation and allowance are delegated to the pure
 * searchOptions helper so this component only owns presentation and interaction.
 *
 * @param {object} props Component properties
 * @param {Array} props.options Menu option tree (as served for the menu)
 * @param {string} props.menuType Menu orientation ("vertical" | "horizontal")
 * @param {function} props.isAllowed Allowance predicate mirroring the menu filter
 * @param {function} props.onSelect Callback launching the selected option
 */
function AweMenuSearch(props) {
  const { options = [], menuType = "vertical", isAllowed = () => true, onSelect } = props;
  const { t } = useTranslation();

  const [open, setOpen] = useState(false);
  // Window coordinates of the panel when it opens next to the rail, none in the expanded menu
  const [railPosition, setRailPosition] = useState(null);
  const [query, setQuery] = useState("");
  const [results, setResults] = useState([]);
  const [active, setActive] = useState(-1);

  const containerRef = useRef(null);
  const inputRef = useRef(null);

  // The vertical menu invites to find an option, as the AWE 5 prototype; the icon toggle of the horizontal menu keeps
  // the search title
  const placeholder = translateLabel("MENU_SEARCH_PLACEHOLDER", t);
  const searchTitle = menuType === "vertical" ? placeholder : translateLabel("BUTTON_SEARCH", t);

  /**
   * Close the option search panel and reset its state.
   */
  const closeSearch = useCallback(() => {
    setOpen(false);
    setRailPosition(null);
    setQuery("");
    setResults([]);
    setActive(-1);
  }, []);

  /**
   * Toggle the option search panel, resetting its state on close.
   */
  const toggleSearch = () => (open ? closeSearch() : openSearch());

  /**
   * Open the option search panel; on the rail it is placed next to the search icon, as the flyouts of the options
   */
  function openSearch() {
    const toggle = containerRef.current?.querySelector(".awe-menu-search-toggle");
    if (toggle && isOnRail(containerRef.current)) {
      const { top, right } = toggle.getBoundingClientRect();
      setRailPosition({ top, left: right });
    }
    setOpen(true);
  }

  /**
   * Recompute search results from the current query.
   * @param {string} value Current query text
   */
  const onSearchChange = (value) => {
    setQuery(value);
    const found = searchOptions(options, value, {
      translate: (key) => translateLabel(key, t),
      isAllowed
    }).map((entry) => ({
      option: entry.option,
      label: entry.path[entry.path.length - 1],
      breadcrumb: entry.path.slice(0, -1).join(" › ")
    }));
    setResults(found);
    setActive(found.length ? 0 : -1);
  };

  /**
   * Launch the selected option and close the search panel.
   * @param {object} entry Search result entry
   */
  const selectResult = useCallback((entry) => {
    const option = entry && entry.option;
    if (option && option.actions) {
      onSelect(option);
    }
    closeSearch();
  }, [onSelect, closeSearch]);

  /**
   * Keyboard navigation inside the search panel.
   * @param {object} event Keydown event
   */
  const handleSearchKey = createKeyHandler([
    {
      shortcut: {key: "ArrowDown", ...ANY_MODIFIERS},
      when: () => results.length > 0,
      handler: (event) => {
        setActive(prev => (prev + 1) % results.length);
        event.preventDefault();
      }
    },
    {
      shortcut: {key: "ArrowUp", ...ANY_MODIFIERS},
      when: () => results.length > 0,
      handler: (event) => {
        setActive(prev => (prev - 1 + results.length) % results.length);
        event.preventDefault();
      }
    },
    {
      shortcut: {key: "Enter", ...ANY_MODIFIERS},
      when: () => results.length > 0,
      handler: (event) => {
        selectResult(results[Math.max(active, 0)]);
        event.preventDefault();
      }
    },
    {
      shortcut: {key: "Escape", ...ANY_MODIFIERS},
      handler: (event) => {
        closeSearch();
        event.preventDefault();
      }
    }
  ]);
  // The keys of an input method composition belong to it (keyCode 229 is Safari's composition end with key "Enter").
  // React does not copy isComposing to its keyboard event: it is read from the native one
  const onSearchKeydown = (event) => event.nativeEvent?.isComposing || event.keyCode === 229 || handleSearchKey(event);

  // Ctrl + K opens the search from anywhere, also with the menu collapsed to the rail
  useKeyboardShortcut([{
    shortcuts: MENU_SEARCH_SHORTCUTS,
    handler: (event) => {
      event.preventDefault();
      if (open) {
        inputRef.current?.focus();
      } else {
        openSearch();
      }
    }
  }]);

  // Focus the input when the panel opens
  useEffect(() => {
    if (open && inputRef.current) {
      inputRef.current.focus();
    }
  }, [open]);

  // Close the search panel when clicking outside of it
  useEffect(() => {
    if (!open) {
      return undefined;
    }
    const onDocumentClick = (event) => {
      if (containerRef.current && !containerRef.current.contains(event.target)) {
        closeSearch();
      }
    };
    document.addEventListener("click", onDocumentClick);
    return () => document.removeEventListener("click", onDocumentClick);
  }, [open, closeSearch]);

  return (
    <div ref={containerRef} className={`awe-menu-search awe-menu-search-${menuType}${open ? " open" : ""}${railPosition ? " awe-menu-search-rail" : ""}`}>
      <button type="button" className="awe-menu-search-toggle" onClick={toggleSearch}
        title={searchTitle} aria-label={searchTitle} aria-expanded={open} aria-keyshortcuts="Control+K Meta+K">
        {getIconNode("pi-search", { "aria-hidden": "true" })}
        {menuType === "vertical" && (
          <>
            <span className="awe-menu-search-toggle-label">{searchTitle}</span>
            <kbd className="awe-menu-search-kbd" aria-hidden="true">Ctrl K</kbd>
          </>
        )}
      </button>
      {open && (
        <div className="awe-menu-search-panel" style={railPosition ?? undefined}>
          <input ref={inputRef} type="text" className="awe-menu-search-input p-inputtext"
            value={query} onChange={(event) => onSearchChange(event.target.value)}
            onKeyDown={onSearchKeydown} placeholder={placeholder} aria-label={placeholder} />
          {results.length > 0 && (
            <ul className="awe-menu-search-results" role="listbox">
              {results.map((entry, index) => (
                <li key={`${entry.option.name}-${index}`} role="presentation">
                  <button type="button" role="option" aria-selected={index === active}
                    className={`awe-menu-search-result${index === active ? " active" : ""}`}
                    onClick={() => selectResult(entry)}
                    onMouseEnter={() => setActive(index)}
                    tabIndex={-1}>
                    <span className="awe-menu-search-label">{entry.label}</span>
                    {entry.breadcrumb && (
                      <span className="awe-menu-search-breadcrumb">{entry.breadcrumb}</span>
                    )}
                  </button>
                </li>
              ))}
            </ul>
          )}
          {query && results.length === 0 && (
            <div className="awe-menu-search-empty">{translateLabel("MENU_SEARCH_EMPTY", t)}</div>
          )}
        </div>
      )}
    </div>
  );
}

AweMenuSearch.propTypes = {
  options: PropTypes.array,
  menuType: PropTypes.oneOf(["vertical", "horizontal"]),
  isAllowed: PropTypes.func,
  onSelect: PropTypes.func.isRequired
};

export default AweMenuSearch;
