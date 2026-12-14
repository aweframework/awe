import React, {useEffect} from "react";
import ViewContainer from "../containers/ViewContainer";
import {Route, Routes} from 'react-router';
import SubViewContainer from "../containers/SubViewContainer";
import {useDispatch, useSelector} from "react-redux";
import {selectSettings} from "../redux/selectors/stateSelectors";
import {updateSettings} from "../redux/actions/settings";
import {navigationActions} from "../redux/actions/navigation";
import PropTypes from "prop-types";

const routes = [
  {path: "/screen/public/:screenId", subroutes: [{path: ":subScreenId"}]},
  {path: "/screen/private/:screenId", subroutes: [{path: ":subScreenId"}]},
  {path: "/screen/:screenId"},
  {path: ""},
];

function View(props) {
  const dispatch = useDispatch();
  const settings = useSelector(selectSettings);
  const {initialURL, reloadCurrentScreen} = settings;

  useEffect(() => {
    if (reloadCurrentScreen) {
      dispatch(updateSettings({reloadCurrentScreen: false}));
      dispatch(navigationActions.navigateTo(initialURL));
    }
  // eslint-disable-next-line react-hooks/exhaustive-deps -- navigates only when the reload flag is raised, not when the initial URL changes
  }, [reloadCurrentScreen]);

  return (
      <Routes>
        {routes.map((route, i) => (
          <Route key={"View" + i} path={route.path} element={<ViewContainer {...props} />}>
          {(route.subroutes || []).map((subRoute, j) => (
            <Route key={"SubView" + j} path={subRoute.path} element={<SubViewContainer {...props} />}/>
          ))}
          </Route>
        ))}
      </Routes>
  );
}

View.propTypes = {
  initialURL: PropTypes.string,
  reloadCurrentScreen: PropTypes.bool,
  name: PropTypes.string
};

export default View;
