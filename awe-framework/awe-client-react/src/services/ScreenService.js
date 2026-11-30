import {
  addEventListenerTimeout,
} from "../utilities";
import {changeClasses} from "../utilities/classChanges";
import {scrollToElement} from "../utilities/reveal";
import i18n from "../i18n/i18n";
import {acceptAction} from "../redux/actions/actions";
import {useLocation} from "react-router";
import {useDispatch, useSelector} from "react-redux";
import {selectSettings} from "../redux/selectors/stateSelectors";
import {updateSettings} from "../redux/actions/settings";
import {
  backAction,
  changeLanguageAction,
  changeThemeAction, getFileAction, logoutAction, redirectAction,
  reloadScreenAction,
  screenAction
} from "../redux/thunks/screen";

/**
 * Screen service (Functional version)
 * @category Services
 */
const useScreenService = () => {

  const dispatch = useDispatch();
  const settings = useSelector(selectSettings);
  const { pathname, search, hash } = useLocation();
  const currentLocation = `${pathname}${search}${hash}`;

  /**
   * Go to screen
   * @param {Action} action Action received
   */
  const screen = (action) => dispatch(screenAction(action, pathname, currentLocation));

  /**
   * Reload current screen
   * @param {Action} action Action received
   */
  const reloadScreen = (action) => dispatch(reloadScreenAction(action, currentLocation));

  /**
   * Go to previous screen
   * @param {Action} action Action received
   */
  const back = (action) => dispatch(backAction(action));

  /**
   * Change application language
   * @param {Action} action Action received
   */
  const changeLanguage = (action) => dispatch(changeLanguageAction(action));

  /**
   * Reload application language
   * @param {Action} action Action received
   */
  const reloadLanguage = (action) => {
    i18n.reloadResources(settings.language);
    dispatch(acceptAction(action));
  };

  /**
   * Change application theme
   * @param {Action} action Action received
   */
  const changeTheme = (action, props) => dispatch(changeThemeAction(action));

  /**
   * Wait x milliseconds
   * @param {Action} action Action received
   */
  const wait = (action) => {
    setTimeout(() => dispatch(acceptAction(action)), action.parameters.target || 1);
  };

  /**
   * Retrieve a file
   * @param {Action} action Action received
   */
  const getFile = (action) => dispatch(getFileAction(action));

  /**
   * Change CSS class
   * @param {Action} action Action received
   * @param {Object} method Method to use
   */
  const changeClass = (action, method) => {
    const tag = document.querySelector(action.target);
    const targetClass = action.parameters[settings.targetActionKey] || "";
    const onAccept = () => dispatch(acceptAction(action));

    // Change the node and remember the change: the node may not be mounted yet (inactive tab), be mounted again later or
    // render its classes again
    changeClasses(tag, action.target, targetClass.split(" "), method);

    if (tag) {
      addEventListenerTimeout(tag, "transitionend", onAccept, onAccept, 500);
    } else {
      // The change is applied when the node is mounted
      onAccept();
    }
  };

  /**
   * Add a CSS class to a tag
   * @param {Action} action Action received
   */
  const addClass = (action) => changeClass(action, "add");

  /**
   * Remove CSS class from a tag
   * @param {Action} action Action received
   */
  const removeClass = (action) => changeClass(action, "remove");

  /**
   * Toggle CSS class from a tag
   * @param {Action} action Action received
   */
  const toggleClass = (action) => changeClass(action, "toggle");

  /**
   * Scroll an element of the screen (its id is the target of the action) into view and give it the focus: the section
   * navigation of a long form (#993)
   * @param {Action} action Action received
   */
  const scrollTo = (action) => {
    scrollToElement(action.target);
    dispatch(acceptAction(action));
  };

  /**
   * Print the current screen
   * @param {Action} action Action received
   */
  const screenPrint = (action) => {
    window.print();
    dispatch(acceptAction(action));
  };

  /**
   * Launch a window resize event so the components recalculate their layout, as the AngularJS client does
   * @param {Action} action Action received
   */
  const resize = (action) => {
    const {delay = 0} = action.parameters || {};
    setTimeout(() => {
      window.dispatchEvent(new Event("resize"));
      dispatch(acceptAction(action));
    }, delay);
  };

  /**
   * Close current window
   * @param {Action} action Action received
   */
  const closeWindow = (action) => {
    window.close();
    dispatch(acceptAction(action));
  };

  /**
   * Reload the whole page (full browser refresh)
   *
   * Unlike the "reload" action (a soft SPA reload), this performs a full
   * page reload so structural screen changes are picked up. Used by the dev
   * hot-reload watcher, which broadcasts a "reload-page" client action.
   * @param {Action} action Action received
   */
  const reloadPage = (action) => {
    window.location.reload();
    dispatch(acceptAction(action));
  };

  /**
   * Logout from the application
   */
  const logout = () => dispatch(logoutAction());

  /**
   * Redirect to a new URL
   * @param {object} action Action received
   */
  const redirect = (action) => dispatch(redirectAction(action));

  /**
   * Turn the dependency system on or off, as AngularJS does: while it is off no dependency is launched, and the changes
   * made meanwhile do not launch them when it is turned on again
   * @param {object} action Action received
   * @param {boolean} active The dependencies are active
   */
  const toggleDependencies = (action, active) => {
    dispatch(updateSettings({activeDependencies: active}));
    dispatch(acceptAction(action));
  };


  const getActions = () => ({
    "screen": screen,
    "reload": reloadScreen,
    "back": back,
    "change-language": changeLanguage,
    "reload-language": reloadLanguage,
    "change-theme": changeTheme,
    "wait": wait,
    "get-file": getFile,
    "add-class": addClass,
    "remove-class": removeClass,
    "toggle-class": toggleClass,
    "scroll-to": scrollTo,
    "print": screenPrint,
    "resize": resize,
    "close-window": closeWindow,
    "reload-page": reloadPage,
    "logout": logout,
    "redirect": redirect,
    "disable-dependencies": (action) => toggleDependencies(action, false),
    "enable-dependencies": (action) => toggleDependencies(action, true),
  });

  return {
    getActions,
  };
};

export default useScreenService;
